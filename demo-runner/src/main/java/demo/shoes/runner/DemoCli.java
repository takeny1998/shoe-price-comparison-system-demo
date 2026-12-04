package demo.shoes.runner;

import demo.shoes.catalog.domain.ListingBinding.Key;
import demo.shoes.catalog.domain.ListingBinding.Target;
import demo.shoes.opportunity.domain.MarketQuote.Scope;
import demo.shoes.opportunity.domain.MarketQuote.Slot;
import demo.shoes.product.application.port.ObservationInput.Input;
import demo.shoes.product.domain.Observation.Listing;
import demo.shoes.product.domain.Observation.TradeSide;
import demo.shoes.opportunity.domain.MarketQuote.Side;
import demo.shoes.integration.application.port.PublicationInput.Round;
import demo.shoes.integration.application.port.PublicationInput.ApprovalResult;

import java.io.PrintStream;
import java.time.Instant;
import java.util.Currency;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class DemoCli {
    private static final List<String> SCENARIOS = List.of("S01", "S02", "S03", "S04", "S05", "S06", "S07");
    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");
    private static final Listing A = new Listing("MARKET_A", "A-1001", "270", TradeSide.BUY);
    private static final Listing B = new Listing("MARKET_B", "B-2002", "270", TradeSide.SELL);
    private static final Scope ITEM = new Scope("DEMO-ITEM-01", "270");
    private static final Target TARGET = new Target(ITEM.item(), ITEM.variant());
    private static final Currency KRW = Currency.getInstance("KRW");

    private DemoCli() {}

    public static void main(String[] args) {
        var selection = args.length == 2 && "--case".equals(args[0]) ? args[1]
                : args.length == 1 ? args[0] : args.length == 0 ? "all" : "";
        if (!List.of("publication", "personalization", "notification", "all", "legacy-all")
                .contains(selection) && !SCENARIOS.contains(selection)) {
            System.err.println("--case publication|personalization|notification|all 중 하나를 선택하십시오.");
            System.exit(2);
            return;
        }
        run(selection, System.out);
    }

    static void run(String selection, PrintStream out) {
        var scenarios = switch (selection) {
            case "all" -> List.of("publication", "personalization", "notification");
            case "legacy-all" -> SCENARIOS;
            default -> List.of(selection);
        };
        for (var scenario : scenarios) {
            out.println("[" + scenario + "]");
            var demo = DemoRuntime.at(START);
            switch (scenario) {
                case "publication" -> publicationProtocol(out);
                case "personalization" -> personalized(out);
                case "notification" -> notification(out);
                case "S01" -> normal(demo, out);
                case "S02" -> reinterpret(demo, out);
                case "S03" -> stale(demo, out);
                case "S04" -> conflictingBinding(demo, out);
                case "S05" -> retry(demo, out);
                case "S06" -> expire(demo, out);
                case "S07" -> recipientIsolation(demo, out);
                default -> throw new IllegalArgumentException("알 수 없는 시나리오입니다.");
            }
        }
    }

    private static void publicationProtocol(PrintStream out) {
        var demo = DemoRuntime.at(START);
        demo.catalog().link(bindingKey(A), TARGET);
        demo.catalog().link(bindingKey(B), TARGET);
        var first = demo.observations().record(input("PUB-A", A, 129000, 1, START));
        var older = demo.publication().start(first.observationId()).orElseThrow();
        out.println("초기 회차 " + demo.publication().findRound(older.key()).orElseThrow());
        out.println("실행 전 단계 " + demo.queue().pendingStages());
        out.println("단계 1 " + demo.queue().runNext());
        out.println("기여 후 회차 " + demo.publication().findRound(older.key()).orElseThrow());
        out.println("단계 2 " + demo.queue().runNext());
        out.println("승인 후 회차 " + demo.publication().findRound(older.key()).orElseThrow());
        out.println("단계 3 " + demo.queue().runNext());
        out.println("공개 후 회차 " + demo.publication().findRound(older.key()).orElseThrow());

        var second = demo.observations().record(input("PUB-B", B, 135000, 1, START));
        var newer = demo.publication().start(second.observationId()).orElseThrow();
        out.println("추가 관측 원본 " + second);
        out.println("미처리 요청 " + demo.queue().pendingStages());
        while (!demo.queue().pendingStages().isEmpty()) {
            out.println("단계 " + demo.queue().runNext());
        }
        out.println("완료 회차 " + demo.publication().findRound(newer.key()).orElseThrow());
        showOpportunity(demo, out);
        out.println("발송 의무 " + demo.publication().findOutbox(newer.key()));
    }

    private static void personalized(PrintStream out) {
        var demo = DemoRuntime.personalizationAt(START);
        var candidate = "SYNTHETIC-CANDIDATE-01";
        demo.members().onCandidatePublished(candidate);
        for (var recipient : List.of("DEMO-RECIPIENT-A", "DEMO-RECIPIENT-B")) {
            out.println(recipient + " 자격 " + demo.members().decision(candidate, recipient).orElseThrow()
                    + " / 전달 의무 " + demo.members().find(candidate, recipient).isPresent());
        }
        out.println("공통 후보 ID 보존 " + candidate);
    }

    private static void notification(PrintStream out) {
        var demo = DemoRuntime.at(START);
        var candidate = "SYNTHETIC-NOTIFICATION-01";
        demo.members().onCandidatePublished(candidate);
        out.println("A 실패 " + demo.members().deliver(candidate, "DEMO-RECIPIENT-A", true));
        out.println("B 완료 " + demo.members().deliver(candidate, "DEMO-RECIPIENT-B", false));
        out.println("A만 재시도 " + demo.members().deliver(candidate, "DEMO-RECIPIENT-A", false));
        out.println("B 상태 유지 " + demo.members().find(candidate, "DEMO-RECIPIENT-B").orElseThrow());
    }

    private static void normal(DemoRuntime demo, PrintStream out) {
        demo.catalog().link(bindingKey(A), TARGET);
        demo.catalog().link(bindingKey(B), TARGET);
        for (var input : List.of(input("S01-A", A, 129000, 1, START), input("S01-B", B, 135000, 1, START))) {
            var observation = demo.observations().record(input);
            var round = publishNext(demo);
            out.println("원본 " + observation);
            out.println("회차 " + demo.publication().findRound(round.key()).orElseThrow());
        }
        demo.publication().dispatchPending().forEach(message -> out.println("Outbox " + message));
        showOpportunity(demo, out);
    }

    private static void reinterpret(DemoRuntime demo, PrintStream out) {
        var recorded = demo.observations().record(input("S02-A", A, 135000, 1, START));
        var signal = demo.bus().takeObservation();
        out.println("연결 전 회차 " + demo.publication().contribute(signal));
        var mapping = demo.catalog().link(bindingKey(A), TARGET);
        var round = demo.publication().contribute(signal).orElseThrow();
        out.println("연결 후 승인 " + demo.publication().approve(round.key()) + " / 공개 "
                + demo.publication().release(round.key()) + " / " + mapping);
        out.println("원본 동일 " + demo.observations().findById(recorded.observationId()).orElseThrow().equals(recorded));
        out.println("원본 " + recorded);
        showOpportunity(demo, out);
    }

    private static void stale(DemoRuntime demo, PrintStream out) {
        demo.catalog().link(bindingKey(A), TARGET);
        var first = demo.observations().record(input("S03-V1", A, 135000, 1, START));
        var older = demo.publication().contribute(demo.bus().takeObservation()).orElseThrow();
        var second = demo.observations().record(input("S03-V2", A, 130000, 2, START));
        var newer = publishNext(demo);
        out.println("이전 회차 승인 " + demo.publication().approve(older.key()));
        out.println("이전 회차 " + demo.publication().findRound(older.key()).orElseThrow());
        out.println("현재 회차 " + demo.publication().findRound(newer.key()).orElseThrow());
        out.println("현재 가격과 소유 회차 " + demo.staging().currentMarketPrice(new Slot(ITEM, A.market(), Side.BUY)).orElseThrow());
        for (var record : List.of(first, second)) {
            out.println("보존 원본 " + demo.observations().findById(record.observationId()).orElseThrow());
        }
    }

    private static void conflictingBinding(DemoRuntime demo, PrintStream out) {
        var original = demo.catalog().link(bindingKey(A), TARGET);
        var observation = demo.observations().record(input("S04-A", A, 135000, 1, START));
        var start = new CompletableFuture<Void>();
        var sameTarget = start.thenApplyAsync(ready -> demo.catalog().link(bindingKey(A), TARGET));
        var competingTarget = start.thenApplyAsync(ready -> {
            try {
                demo.catalog().link(bindingKey(A), new Target("DEMO-ITEM-02", "270"));
                return "충돌 요청이 승인됨";
            } catch (IllegalStateException conflict) {
                return "결합 거절 " + conflict.getMessage();
            }
        });
        start.complete(null);
        out.println("동시 재연결 요청 중 기존 대상 유지 " + sameTarget.join().equals(original));
        out.println(competingTarget.join());
        out.println("기존 결합 유지 " + demo.catalog().findBinding(bindingKey(A)).orElseThrow().equals(original));
        out.println("원본 유지 " + demo.observations().findById(observation.observationId()).orElseThrow().equals(observation));
    }

    private static void retry(DemoRuntime demo, PrintStream out) {
        demo.catalog().link(bindingKey(A), TARGET);
        demo.catalog().link(bindingKey(B), TARGET);
        demo.observations().record(input("S05-B", B, 135000, 1, START));
        publishNext(demo);
        var input = input("S05-A", A, 129000, 1, START);
        var observation = demo.observations().record(input);
        var round = publishNext(demo);
        var published = demo.opportunity().findOpportunity(ITEM);
        var message = demo.publication().findOutbox(round.key()).orElseThrow();
        demo.bus().loseNextAcknowledgmentFor(message.id());
        out.println("첫 전달 " + demo.publication().dispatchPending());
        out.println("실패 후 회차 " + demo.publication().findRound(round.key()).orElseThrow());
        out.println("중복 입력 원본 동일 " + demo.observations().record(input).equals(observation));
        demo.bus().observationRecorded(observation.observationId());
        var repeated = demo.publication().contribute(demo.bus().takeObservation()).orElseThrow();
        out.println("재전달 회차 " + repeated + " / 승인 " + demo.publication().approve(repeated.key()));
        out.println("재시도 " + demo.publication().dispatchPending());
        out.println("수신 ID " + demo.bus().acceptedIds());
        out.println("공개 유지 " + demo.opportunity().findOpportunity(ITEM).equals(published));
    }

    private static void expire(DemoRuntime demo, PrintStream out) {
        demo.catalog().link(bindingKey(A), TARGET);
        demo.catalog().link(bindingKey(B), TARGET);
        var first = demo.observations().record(input("S06-A", A, 135000, 1, START));
        var second = demo.observations().record(input("S06-B", B, 129000, 1, START.plusSeconds(3600)));
        demo.clock().moveTo(START.plusSeconds(3600));
        publishNext(demo);
        publishNext(demo);
        demo.clock().moveTo(START.plusSeconds(86399));
        out.println("만료 직전 " + demo.clock().instant());
        showOpportunity(demo, out);
        demo.clock().moveTo(START.plusSeconds(86400));
        out.println("첫 시장 만료 시점 " + demo.clock().instant());
        showOpportunity(demo, out);
        for (var record : List.of(first, second)) {
            out.println("보존 원본 " + demo.observations().findById(record.observationId()).orElseThrow());
        }
    }

    private static void recipientIsolation(DemoRuntime demo, PrintStream out) {
        demo.catalog().link(bindingKey(A), TARGET);
        demo.catalog().link(bindingKey(B), TARGET);
        demo.observations().record(input("S07-B", B, 135000, 1, START));
        publishNext(demo);
        demo.observations().record(input("S07-A", A, 129000, 1, START));
        var round = publishNext(demo);
        demo.publication().dispatchPending();
        var deliveryId = demo.publication().findOutbox(round.key()).orElseThrow().id();
        out.println("첫 수신자 실패 " + demo.members().deliver(deliveryId, "DEMO-RECIPIENT-A", true));
        out.println("두 번째 수신자 성공 " + demo.members().deliver(deliveryId, "DEMO-RECIPIENT-B", false));
        out.println("첫 수신자 재시도 " + demo.members().deliver(deliveryId, "DEMO-RECIPIENT-A", false));
        out.println("두 번째 수신자 유지 " + demo.members().find(deliveryId, "DEMO-RECIPIENT-B").orElseThrow());
    }

    private static Round publishNext(DemoRuntime demo) {
        var round = demo.publication().contribute(demo.bus().takeObservation()).orElseThrow();
        if (demo.publication().approve(round.key()) == ApprovalResult.APPROVED) {
            demo.publication().release(round.key());
        }
        return round;
    }

    private static void showOpportunity(DemoRuntime demo, PrintStream out) {
        var result = demo.opportunity().findOpportunity(ITEM);
        var evaluated = result.evaluation();
        out.println("공개 여부 " + result.released() + " / 비교 상태 " + evaluated.status());
        evaluated.candidate().ifPresent(candidate -> out.printf(
                "합성 구매가 %d / 판매가 %d / 정책 미반영 차익 %d%n",
                candidate.buying().amount(), candidate.selling().amount(), candidate.grossDifference()));
        evaluated.prices().forEach(price -> out.println("비교 근거 " + price));
    }

    private static Key bindingKey(Listing listing) {
        return new Key(listing.market(), listing.listing(), listing.variant());
    }

    private static Input input(String id, Listing listing, long amount, long sequence, Instant observedAt) {
        return new Input(id, listing, amount, KRW, observedAt, sequence);
    }
}
