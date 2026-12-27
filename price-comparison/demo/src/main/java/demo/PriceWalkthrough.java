package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.UpdateItemCommand;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.CollectionMessages.ApprovalRequest;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.UUID;

final class PriceWalkthrough {
    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
    private final DemoRuntime demo;
    private final PrintStream out;

    private PriceWalkthrough(DemoRuntime demo, PrintStream out) {
        this.demo = demo;
        this.out = out;
    }

    static void run(String[] args, PrintStream out) {
        try (var demo = new DemoConfiguration().start(Clock.fixed(NOW, ZoneOffset.UTC))) {
            new PriceWalkthrough(demo, out).compare(args);
        }
    }

    private void compare(String[] args) {
        String mode = args[0];
        int count = switch (mode) {
            case "order", "late", "restore" -> 4;
            case "resize", "price", "expired" -> 3;
            default -> throw new IllegalArgumentException("가격비교 실행 방법은 java Demo.java에서 확인하세요.");
        };
        if (args.length != count) {
            throw new IllegalArgumentException("구매가와 판매가를 순서대로 입력하세요. 가격 변경 시 새 구매가를 사이에 넣습니다.");
        }
        var original = new ItemId(UUID.randomUUID());
        var corrected = new ItemId(UUID.randomUUID());
        out.println("\n구매가를 260 사이즈에 연결합니다. 비교 시각은 12:00 UTC입니다.");
        var first = collect(TradeType.BUYING, "001", args[1], 30, mode.equals("expired") ? 0 : 60);
        identify(first, original);
        switch (mode) {
            case "late", "resize" -> {
                var held = holdApproval();
                show("첫 요청 · 승인 요청은 보류", first.flowId());
                if (mode.equals("resize")) {
                    var correction = UUID.randomUUID();
                    demo.collection().updateItem(new UpdateItemCommand(correction, first.collectionId(), corrected));
                    out.println("  같은 수집에서 사이즈만 정정  260 → 265");
                    finish("정정 요청", correction);
                } else {
                    var next = collect(TradeType.BUYING, "001", args[2], 20, 60);
                    identify(next, original);
                    finish("새 요청", next.flowId());
                }
                demo.bus().dispatch(held);
                finish("뒤늦게 도착한 첫 요청", first.flowId());
            }
            case "order", "restore" -> {
                finish("첫 요청", first.flowId());
                var next = collect(TradeType.BUYING, "001", args[2], 20, 60);
                identify(next, original);
                if (mode.equals("restore")) {
                    var held = holdApproval();
                    show("두 번째 요청 · 승인 요청은 보류", next.flowId());
                    out.println("  같은 금액을 다시 수집하되 사이즈를 지정하지 않고 두 번째 승인을 재개합니다.");
                    collect(TradeType.BUYING, "001", args[2], 10, 60);
                    demo.bus().dispatch(held);
                }
                finish("두 번째 요청", next.flowId());
            }
            default -> finish("첫 요청", first.flowId());
        }
        out.printf("판매가 도착 전  →  차액 %d건%n", demo.profits().find(new ProfitQuery(original)).size());
        String sale = args[args.length - 1];
        sell("260", original, sale);
        if (mode.equals("resize")) sell("265", corrected, sale);
        out.println(switch (mode) {
            case "late", "restore", "resize" -> "코드 보기  →  UpdateDomainServiceImpl.compensateOwnedPrices";
            default -> "코드 보기  →  ComparisonDomainServiceImpl.compare";
        });
    }

    private CollectionCommand collect(TradeType side, String code, String won, long age, long lifetimeLeft) {
        var command = new CollectionCommand(UUID.randomUUID(), new CollectionId(UUID.randomUUID()),
                new ProductMarketId(side == TradeType.BUYING ? "구매" : "판매", code), side,
                new Money(BigDecimal.valueOf(Long.parseLong(won))), NOW.minusSeconds(age), NOW.plusSeconds(lifetimeLeft));
        demo.collection().collect(command);
        var saved = demo.collection().findCollection(command.collectionId()).orElseThrow();
        out.printf(Locale.KOREA, "%s  %s 시장  %,d원 수집  (유효 종료 %s)%n",
                saved.collectedAt().atOffset(ZoneOffset.UTC).toLocalTime(), command.marketId().marketCode(),
                saved.price().amount().longValueExact(), saved.validUntil().atOffset(ZoneOffset.UTC).toLocalTime());
        return command;
    }

    private void identify(CollectionCommand command, ItemId item) {
        demo.collection().updateItem(new UpdateItemCommand(command.flowId(), command.collectionId(), item));
    }

    private MessageEnvelope<?> holdApproval() {
        while (true) {
            demo.publishPending();
            var message = demo.bus().poll().orElseThrow();
            if (message.payload() instanceof ApprovalRequest) return message;
            demo.bus().dispatch(message);
            if (!demo.bus().failed().isEmpty()) throw demo.bus().failed().getFirst().cause();
        }
    }

    private void finish(String label, UUID flow) {
        demo.drainMessages();
        if (!demo.bus().failed().isEmpty()) throw demo.bus().failed().getFirst().cause();
        show(label, flow);
    }

    private void show(String label, UUID flow) {
        var id = demo.replacements().findByFlowId(flow).orElseThrow();
        var result = demo.replacements().findById(id).orElseThrow();
        String status = switch (result.status()) {
            case PENDING -> "처리 대기";
            case UPDATED -> "가격 반영";
            case APPROVED -> "승인";
            case CANCELLING -> "취소 중";
            case CANCELLED -> "취소 완료";
        };
        out.printf("  %s  →  %s%n", label, status);
        result.failures().forEach(reason -> out.println("  └ " + reason));
    }

    private void sell(String size, ItemId item, String won) {
        var sale = collect(TradeType.SELLING, size, won, 5, 60);
        identify(sale, item);
        finish(size + " 사이즈 판매가", sale.flowId());
        var results = demo.profits().find(new ProfitQuery(item));
        out.printf("%s 사이즈  →  차액 %d건%n", size, results.size());
        for (var profit : results) {
            out.printf(Locale.KOREA, "  판매 %,d원 − 구매 %,d원 = 차액 %,d원%n",
                    profit.sellingPrice().amount().longValueExact(), profit.buyingPrice().amount().longValueExact(),
                    profit.amount().amount().longValueExact());
        }
    }
}
