package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionFindResult;
import demo.collection.application.ports.input.service.CollectionApplicationService.UpdateItemCommand;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.CollectionMessages.ApprovalRequest;
import demo.common.messaging.MarketMessages.CancellationRequest;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.market.domain.valueobject.ProfitId;
import demo.replacement.application.ports.input.service.ReplacementApplicationService.ReplacementResult;

import java.io.PrintStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

final class PriceWalkthrough {
    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");
    private static final ProductMarketId PURCHASE_PRODUCT = new ProductMarketId("구매", "001");
    private final DemoRuntime demo;

    private final PrintStream out;

    private PriceWalkthrough(DemoRuntime demo, PrintStream out) {
        this.demo = demo;
        this.out = out;
    }

    private enum Scenario {
        LATE, ORDER, RESTORE, RESIZE, SALE_BEFORE_RESIZE, PRICE, EXPIRED, SALE_FIRST, MARKETS, HISTORY
    }

    static int run(String[] args, PrintStream out) {
        final Scenario scenario;
        switch (args[0]) {
            case "late" -> scenario = Scenario.LATE;
            case "order" -> scenario = Scenario.ORDER;
            case "restore" -> scenario = Scenario.RESTORE;
            case "resize" -> scenario = Scenario.RESIZE;
            case "sale-before-resize" -> scenario = Scenario.SALE_BEFORE_RESIZE;
            case "price" -> scenario = Scenario.PRICE;
            case "sale-first" -> scenario = Scenario.SALE_FIRST;
            case "markets" -> scenario = Scenario.MARKETS;
            case "history" -> scenario = Scenario.HISTORY;
            case "expired" -> scenario = Scenario.EXPIRED;
            default -> {
                out.println(
                        "실험 이름은 late, order, restore, resize, sale-before-resize, price,"
                            + " sale-first, expired, markets, history 중에서 선택하세요.");
                return 2;
            }
        }

        List<String> inputs = switch (scenario) {
            case ORDER, LATE, RESTORE, HISTORY -> List.of("구매가", "새 구매가", "판매가");
            case MARKETS -> List.of("구매가", "추가 시장 구매가", "판매가");
            case RESIZE, SALE_BEFORE_RESIZE, PRICE, EXPIRED, SALE_FIRST -> List.of("구매가", "판매가");
        };
        if (args.length != inputs.size() + 1) {
            out.println(String.join(", ", inputs) + "를 입력하세요.");
            return 2;
        }

        ArrayList<Money> prices = new ArrayList<Money>(inputs.size());
        for (int i = 1; i < args.length; i++) {
            if (!args[i].matches("[1-9][0-9]{0,8}")) {
                out.printf("%s 오류 · 쉼표 없이 1~9자리 양의 정수를 입력하세요.%n", inputs.get(i - 1));
                return 2;
            }

            prices.add(new Money(new BigDecimal(args[i])));
        }

        try (DemoRuntime demo = new DemoConfiguration().start(Clock.fixed(NOW, ZoneOffset.UTC))) {
            new PriceWalkthrough(demo, out).compare(scenario, prices);
        }

        return 0;
    }

    private void compare(Scenario scenario, List<Money> prices) {
        ItemId original = new ItemId(UUID.randomUUID());
        if (scenario == Scenario.SALE_FIRST) {
            out.println("\n판매가를 먼저 받습니다. 표시한 시각은 각 시장의 수집 시각입니다. 비교 시각은 12:00 UTC입니다.");
            recordSale("260", original, prices.getLast());
            out.printf(
                    "구매가 도착 전  →  차액 %d건%n", demo.profits().find(new ProfitQuery(original)).size());
        } else {
            out.println("\n구매가를 260 사이즈에 연결합니다. 비교 시각은 12:00 UTC입니다.");
        }

        List<ProfitFindResult> beforeCorrection = List.of();
        boolean resize = scenario == Scenario.RESIZE || scenario == Scenario.SALE_BEFORE_RESIZE;
        ItemId corrected = new ItemId(UUID.randomUUID());
        Collected first =
                collect(
                        TradeType.BUYING,
                        PURCHASE_PRODUCT,
                        prices.getFirst(),
                        30,
                        scenario == Scenario.EXPIRED ? 0 : 60);
        identify(first, original);
        switch (scenario) {
            case LATE, RESIZE, SALE_BEFORE_RESIZE -> {
                MessageEnvelope<?> held = demo.holdNext(ApprovalRequest.class);
                show("첫 요청 · 승인 요청은 보류", first.flowId());
                if (scenario == Scenario.SALE_BEFORE_RESIZE) {
                    recordSale("260", original, prices.getLast());
                    beforeCorrection = demo.profits().find(new ProfitQuery(original));
                    out.printf("정정 전 260 사이즈  →  차액 %d건%n", beforeCorrection.size());
                }

                if (resize) {
                    UUID correction = UUID.randomUUID();
                    demo.collection()
                            .updateItem(
                                    UpdateItemCommand.builder()
                                            .flowId(correction)
                                            .collectionId(first.collectionId())
                                            .itemId(corrected)
                                            .build());
                    out.println("  같은 수집에서 사이즈만 정정  260 → 265");
                    finish("정정 요청", correction);
                } else {
                    Collected next = collect(TradeType.BUYING, PURCHASE_PRODUCT, prices.get(1), 20, 60);
                    identify(next, original);
                    finish("새 요청", next.flowId());
                }

                resumeApproval(held, first.flowId());
                finish("뒤늦게 도착한 첫 요청", first.flowId());
            }

            case MARKETS -> {
                finish("첫 구매시장", first.flowId());
                Collected another =
                        collect(
                                TradeType.BUYING,
                                new ProductMarketId("추가 구매", "001"),
                                prices.get(1),
                                20,
                                60);
                identify(another, original);
                finish("추가 구매시장", another.flowId());
            }

            case ORDER, RESTORE -> {
                finish("첫 요청", first.flowId());
                Collected next = collect(TradeType.BUYING, PURCHASE_PRODUCT, prices.get(1), 20, 60);
                identify(next, original);
                if (scenario == Scenario.RESTORE) {
                    MessageEnvelope<?> held = demo.holdNext(ApprovalRequest.class);
                    show("두 번째 요청 · 승인 요청은 보류", next.flowId());
                    out.println("  같은 금액을 다시 수집하되 사이즈를 지정하지 않고 두 번째 승인을 재개합니다.");
                    collect(TradeType.BUYING, PURCHASE_PRODUCT, prices.get(1), 10, 60);
                    resumeApproval(held, next.flowId());
                }

                finish("두 번째 요청", next.flowId());
            }

            case PRICE, EXPIRED, HISTORY -> finish("첫 요청", first.flowId());
            case SALE_FIRST -> finish("260 사이즈 구매가", first.flowId());
        }

        if (scenario == Scenario.ORDER
                || scenario == Scenario.LATE
                || scenario == Scenario.RESTORE
                || resize
                || scenario == Scenario.EXPIRED) {
            Optional<Money> price = demo.items().findActivePrice(first.productId(), original);
            String label = switch (scenario) {
                case ORDER -> "승인 후";
                case EXPIRED -> "시장에 남은";
                default -> "취소 후";
            };
            out.println(
                    label
                            + " 260 사이즈 구매가  →  "
                            + price
                                    .map(
                                            value ->
                                                    String.format(
                                                            Locale.KOREA,
                                                            "%,d원",
                                                            value.amount().longValueExact()))
                                    .orElse("활성 가격 없음"));
        }

        if (scenario != Scenario.SALE_FIRST && scenario != Scenario.SALE_BEFORE_RESIZE) {
            out.printf(
                    "판매가 도착 전  →  차액 %d건%n", demo.profits().find(new ProfitQuery(original)).size());
            recordSale("260", original, prices.getLast());
        }

        if (scenario == Scenario.HISTORY) {
            showPriceChange(original, prices.get(1));
        } else if (scenario == Scenario.SALE_BEFORE_RESIZE) {
            out.println("취소 후 260 사이즈 조회");
            showHistory(new ProfitQuery(original), beforeCorrection, "정정 전", "정정 후");
        } else {
            showProfits("260", original, scenario);
        }

        if (resize) {
            recordSale("265", corrected, prices.getLast());
            showProfits("265", corrected, scenario);
        }

        out.println(
                switch (scenario) {
                    case HISTORY ->
                            "가격 비교  →  ComparisonDomainServiceImpl.compare\n"
                                + "이력 조회  →  ComparisonJpaRepository.findProfitsByItemId";
                    case LATE, RESTORE, RESIZE, SALE_BEFORE_RESIZE ->
                            "코드 보기  →  UpdateDomainServiceImpl.compensateOwnedPrices";
                    case PRICE, EXPIRED, SALE_FIRST, ORDER, MARKETS ->
                            "코드 보기  →  ComparisonDomainServiceImpl.compare";
                });
    }

    private record Collected(UUID flowId, CollectionId collectionId, ProductId productId) {}

    private Collected collect(TradeType side, ProductMarketId market, Money price, long age, long lifetimeLeft) {
        CollectionCommand command =
                CollectionCommand.builder()
                        .flowId(UUID.randomUUID())
                        .collectionId(new CollectionId(UUID.randomUUID()))
                        .marketCode(market.marketCode())
                        .marketProductCode(market.marketProductCode())
                        .tradeType(side)
                        .price(price.amount())
                        .collectedAt(NOW.minusSeconds(age))
                        .validUntil(NOW.plusSeconds(lifetimeLeft))
                        .build();
        demo.collection().collect(command);
        CollectionFindResult saved = demo.collection()
                .findCollection(command.collectionId())
                .orElseThrow();
        out.printf(Locale.KOREA, "%s  %s 시장  %,d원 수집  (유효 종료 %s)%n",
                saved.collectedAt().atOffset(ZoneOffset.UTC).toLocalTime(), command.marketCode(),
                saved.price().amount().longValueExact(), saved.validUntil().atOffset(ZoneOffset.UTC).toLocalTime());
        return new Collected(command.flowId(), saved.collectionId(), saved.productId());
    }

    private void identify(Collected collected, ItemId item) {
        demo.collection()
                .updateItem(
                        UpdateItemCommand.builder()
                                .flowId(collected.flowId())
                                .collectionId(collected.collectionId())
                                .itemId(item)
                                .build());
    }

    private void resumeApproval(MessageEnvelope<?> approval, UUID flow) {
        demo.bus().dispatch(approval);
        MessageEnvelope<?> cancellation = demo.holdNext(CancellationRequest.class);
        show("시장에 취소 요청 전달 전", flow);
        demo.bus().dispatch(cancellation);
    }

    private void finish(String label, UUID flow) {
        demo.drainMessages();
        for (String reason : show(label, flow).failures()) {
            out.println("  └ " + reason);
        }
    }

    private ReplacementResult show(String label, UUID flow) {
        ReplacementId id = demo.replacements()
                .findByFlowId(flow)
                .orElseThrow();
        ReplacementResult result = demo.replacements()
                .findById(id)
                .orElseThrow();
        String status = switch (result.status()) {
            case PENDING -> "처리 대기";
            case UPDATED -> "가격 반영";
            case APPROVED -> "승인";
            case CANCELLING -> "취소 중";
            case CANCELLED -> "취소 완료";
        };
        out.printf("  %s  →  %s%n", label, status);
        return result;
    }

    private void recordSale(String size, ItemId item, Money price) {
        Collected sale = collect(TradeType.SELLING, new ProductMarketId("판매", size), price, 5, 60);
        identify(sale, item);
        finish(size + " 사이즈 판매가", sale.flowId());
    }

    private void showProfits(String size, ItemId item, Scenario scenario) {
        List<ProfitFindResult> results = demo.profits().find(new ProfitQuery(item));
        out.printf("%s 사이즈  →  차액 %d건%n", size, results.size());
        for (ProfitFindResult profit : results) {
            String source = scenario == Scenario.MARKETS ? profit.buyingMarketCode() + " 시장" : "구매";
            showProfit(profit, source);
        }
    }

    private void showPriceChange(ItemId item, Money newPrice) {
        ProfitQuery query = new ProfitQuery(item);
        List<ProfitFindResult> previous = demo.profits().find(query);
        out.printf("구매가 변경 전  →  차액 이력 %d건%n", previous.size());
        Collected next = collect(TradeType.BUYING, PURCHASE_PRODUCT, newPrice, 1, 60);
        identify(next, item);
        finish("새 구매가", next.flowId());
        Money active = demo.items()
                .findActivePrice(next.productId(), item)
                .orElseThrow();
        out.printf(Locale.KOREA, "변경 후 260 사이즈 구매가  →  %,d원%n", active.amount().longValueExact());
        showHistory(query, previous, "첫 구매 수집", "두 번째 구매 수집");
    }

    private void showHistory(ProfitQuery query, List<ProfitFindResult> previous, String earlier, String later) {
        List<ProfitId> previousIds = previous
                .stream()
                .map(ProfitFindResult::id)
                .toList();
        List<ProfitFindResult> history = demo.profits().find(query);
        int added = 0;
        for (ProfitFindResult profit : history) {
            if (previousIds.contains(profit.id())) {
                out.printf("  %s · 기존", earlier);
            } else {
                out.printf("  %s · 신규", later);
                added++;
            }

            showProfit(profit, "구매");
        }

        out.printf("차액 이력 %d건 · 새 기록 %d건%n", history.size(), added);
    }

    private void showProfit(ProfitFindResult profit, String source) {
        out.printf(Locale.KOREA, "  판매 %,d원 − %s %,d원 = 차액 %,d원%n",
                profit.sellingPrice().amount().longValueExact(), source, profit.buyingPrice().amount().longValueExact(),
                profit.amount().amount().longValueExact());
    }
}
