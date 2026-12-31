package demo;

import static org.junit.jupiter.api.Assertions.*;

import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionFindResult;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionReceipt;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.CollectionMessages.ApprovalRequest;
import demo.common.messaging.MarketMessages.CancellationRequest;
import demo.common.messaging.MarketMessages.UpdateResponse;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;
import demo.replacement.application.ports.input.service.ReplacementApplicationService.ReplacementResult;
import demo.replacement.domain.valueobject.ReplacementStatus;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

class DemoRuntimeTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    @Test
    void runsBothMarketsAndPublishesTheOriginalPrices() {
        try (DemoRuntime demo = new DemoConfiguration().start(clock)) {
            ItemId item = new ItemId(UUID.randomUUID());
            ProfitQuery query = new ProfitQueryHandler.ProfitQuery(item);
            for (TradeType type : List.of(TradeType.BUYING, TradeType.SELLING)) {
                boolean buying = type == TradeType.BUYING;
                CollectionCommand cmd =
                        CollectionApplicationService.CollectionCommand.builder()
                                .flowId(UUID.randomUUID())
                                .collectionId(new CollectionId(UUID.randomUUID()))
                                .marketCode(buying ? "구매" : "판매")
                                .marketProductCode("001")
                                .tradeType(type)
                                .price(BigDecimal.valueOf(buying ? 100000 : 150000))
                                .collectedAt(now)
                                .validUntil(now.plusSeconds(30))
                                .build();
                CollectionReceipt receipt = demo.collection().collect(cmd);
                demo.collection()
                        .updateItem(
                                CollectionApplicationService.UpdateItemCommand.builder()
                                        .flowId(cmd.flowId())
                                        .collectionId(receipt.collectionId())
                                        .itemId(item)
                                        .build());
                demo.drainMessages();
                assertTrue(demo.bus().failed().isEmpty());
                if (buying) assertTrue(demo.profits().find(query).isEmpty());
            }
            List<ProfitFindResult> results = demo.profits().find(query);
            assertEquals(1, results.size());
            ProfitFindResult profit = results.getFirst();
            assertEquals("구매", profit.buyingMarketCode());
            assertEquals("판매", profit.sellingMarketCode());
            assertEquals(new Money(BigDecimal.valueOf(100000)), profit.buyingPrice());
            assertEquals(new Money(BigDecimal.valueOf(150000)), profit.sellingPrice());
            assertEquals(new Money(BigDecimal.valueOf(50000)), profit.amount());
        }
    }

    @Test
    void lateApprovalCannotUndoTheCorrectedSize() {
        try (DemoRuntime demo = new DemoConfiguration().start(clock)) {
            ItemId size260 = new ItemId(UUID.randomUUID());
            ItemId size265 = new ItemId(UUID.randomUUID());
            CollectionCommand purchase =
                    CollectionApplicationService.CollectionCommand.builder()
                            .flowId(UUID.randomUUID())
                            .collectionId(new CollectionId(UUID.randomUUID()))
                            .marketCode("구매")
                            .marketProductCode("001")
                            .tradeType(TradeType.BUYING)
                            .price(BigDecimal.valueOf(100000))
                            .collectedAt(now.minusSeconds(10))
                            .validUntil(now.plusSeconds(30))
                            .build();
            demo.collection().collect(purchase);
            demo.collection()
                    .updateItem(
                            CollectionApplicationService.UpdateItemCommand.builder()
                                    .flowId(purchase.flowId())
                                    .collectionId(purchase.collectionId())
                                    .itemId(size260)
                                    .build());

            // 구매가가 시장에 반영된 뒤, 원천에 도착할 첫 승인 요청만 보류한다.
            MessageEnvelope<?> delayed = demo.holdNext(ApprovalRequest.class);
            ReplacementId first = demo.replacements()
                    .findByFlowId(purchase.flowId())
                    .orElseThrow();
            assertEquals(ReplacementStatus.UPDATED, demo.replacements().findById(first).orElseThrow().status());

            // 새 가격을 수집하지 않고 같은 수집의 사이즈만 정정한다.
            UUID correction = UUID.randomUUID();
            demo.collection()
                    .updateItem(
                            CollectionApplicationService.UpdateItemCommand.builder()
                                    .flowId(correction)
                                    .collectionId(purchase.collectionId())
                                    .itemId(size265)
                                    .build());
            demo.drainMessages();
            ReplacementId second = demo.replacements()
                    .findByFlowId(correction)
                    .orElseThrow();
            assertEquals(ReplacementStatus.APPROVED, demo.replacements().findById(second).orElseThrow().status());
            CollectionFindResult observation = demo.collection()
                    .findCollection(purchase.collectionId())
                    .orElseThrow();
            assertEquals(2, observation.revision());
            assertEquals(size265, observation.itemId());
            assertEquals(purchase.price(), observation.price().amount());
            assertEquals(purchase.collectedAt(), observation.collectedAt());

            demo.bus().dispatch(delayed);
            MessageEnvelope<?> cancellation = demo.holdNext(CancellationRequest.class);
            assertEquals(
                    first.value(),
                    assertInstanceOf(CancellationRequest.class, cancellation.payload())
                            .replacementId());
            assertEquals(ReplacementStatus.CANCELLING, demo.replacements().findById(first).orElseThrow().status());
            demo.bus().dispatch(cancellation);

            MessageEnvelope<?> response = demo.holdNext(UpdateResponse.class);
            UpdateResponse compensation = assertInstanceOf(UpdateResponse.class, response.payload());
            assertEquals(first.value(), compensation.replacementId());
            assertEquals("CANCELLED", compensation.status());
            assertEquals(ReplacementStatus.CANCELLING, demo.replacements().findById(first).orElseThrow().status());
            demo.bus().dispatch(response);
            demo.drainMessages();
            ReplacementResult cancelled = demo.replacements()
                    .findById(first)
                    .orElseThrow();
            assertEquals(ReplacementStatus.CANCELLED, cancelled.status());
            assertEquals(List.of("수집 식별 순서가 일치하지 않습니다."), cancelled.failures());

            // 취소 뒤 두 사이즈 모두에 판매가를 넣어 실제 비교에 남은 구매가를 확인한다.
            for (ItemId item : List.of(size260, size265)) {
                CollectionCommand sale =
                        CollectionApplicationService.CollectionCommand.builder()
                                .flowId(UUID.randomUUID())
                                .collectionId(new CollectionId(UUID.randomUUID()))
                                .marketCode("판매")
                                .marketProductCode(item.equals(size260) ? "260" : "265")
                                .tradeType(TradeType.SELLING)
                                .price(BigDecimal.valueOf(150000))
                                .collectedAt(now)
                                .validUntil(now.plusSeconds(30))
                                .build();
                demo.collection().collect(sale);
                demo.collection()
                        .updateItem(
                                CollectionApplicationService.UpdateItemCommand.builder()
                                        .flowId(sale.flowId())
                                        .collectionId(sale.collectionId())
                                        .itemId(item)
                                        .build());
                demo.drainMessages();
                ReplacementId saleId = demo.replacements()
                        .findByFlowId(sale.flowId())
                        .orElseThrow();
                assertEquals(ReplacementStatus.APPROVED, demo.replacements().findById(saleId).orElseThrow().status());
            }
            assertTrue(demo.bus().failed().isEmpty());
            assertTrue(demo.profits().find(new ProfitQueryHandler.ProfitQuery(size260)).isEmpty());
            List<ProfitFindResult> results = demo.profits().find(new ProfitQueryHandler.ProfitQuery(size265));
            assertEquals(1, results.size());
            assertEquals(new Money(BigDecimal.valueOf(50000)), results.getFirst().amount());
        }
    }

    @Test
    void replayShowsWhichPriceSurvivesEachCancellation() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            PriceWalkthrough.run(new String[]{"late", "95000", "103000", "132000"}, out);
            String late = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(late.contains("취소 후 260 사이즈 구매가  →  103,000원"), late);
            assertTrue(late.contains("뒤늦게 도착한 첫 요청  →  취소 완료"));
            assertTrue(late.contains("판매 132,000원 − 구매 103,000원 = 차액 29,000원"));
            bytes.reset();
            PriceWalkthrough.run(new String[]{"restore", "95000", "103000", "132000"}, out);
            String restored = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(restored.contains("취소 후 260 사이즈 구매가  →  95,000원"), restored);
            assertTrue(restored.contains("두 번째 요청  →  취소 완료"));
            assertTrue(restored.contains("260 사이즈  →  차액 0건"), restored);
        }
    }

    @Test
    void rejectsUnreadableSaleBeforeTheFirstPurchase() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(2, PriceWalkthrough.run(new String[]{"price", "100000", "x"}, output));
        }
        assertEquals(
                "판매가 오류 · 쉼표 없이 1~9자리 양의 정수를 입력하세요.",
                bytes.toString(StandardCharsets.UTF_8).strip());
    }

    @Test
    void comparesWhenAnEarlierPurchaseArrivesAfterTheSale() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(
                    0,
                    PriceWalkthrough.run(new String[] {"sale-first", "95000", "132000"}, output));
        }
        String trace = bytes.toString(StandardCharsets.UTF_8);
        int sale = trace.indexOf("11:59:55  판매 시장  132,000원 수집");
        int waiting = trace.indexOf("구매가 도착 전  →  차액 0건");
        int purchase = trace.indexOf("11:59:30  구매 시장  95,000원 수집");
        assertTrue(sale >= 0 && waiting > sale && purchase > waiting, trace);
        assertTrue(trace.contains("260 사이즈  →  차액 1건"));
        assertTrue(trace.contains("판매 132,000원 − 구매 95,000원 = 차액 37,000원"));
    }

    @Test
    void sameProductCodeInAnotherMarketDoesNotReplaceTheFirstPurchase() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(
                    0,
                    PriceWalkthrough.run(
                            new String[] {"markets", "97000", "114000", "140000"}, output));
        }
        String trace = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(trace.contains("260 사이즈  →  차액 2건"), trace);
        assertTrue(trace.contains("판매 140,000원 − 구매 시장 97,000원 = 차액 43,000원"), trace);
        assertTrue(trace.contains("판매 140,000원 − 추가 구매 시장 114,000원 = 차액 26,000원"), trace);
    }

    @Test
    void distinguishesRecordedProfitFromThePriceAfterAnIncrease() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(
                    0,
                    PriceWalkthrough.run(
                            new String[] {"history", "97000", "144000", "140000"}, output));
            String trace = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(trace.contains("변경 후 260 사이즈 구매가  →  144,000원"), trace);
            assertTrue(trace.contains("차액 이력 1건 · 새 기록 0건"), trace);
            assertTrue(trace.contains("기존  판매 140,000원 − 구매 97,000원 = 차액 43,000원"), trace);
            bytes.reset();
            assertEquals(
                    0,
                    PriceWalkthrough.run(
                            new String[] {"history", "97000", "114000", "140000"}, output));
            trace = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(trace.contains("차액 이력 2건 · 새 기록 1건"), trace);
            assertTrue(trace.contains("기존  판매 140,000원 − 구매 97,000원 = 차액 43,000원"), trace);
            assertTrue(trace.contains("신규  판매 140,000원 − 구매 114,000원 = 차액 26,000원"), trace);
        }
    }

    @Test
    void reportsFailedComparisonInsteadOfReturningAnEmptyResult() {
        try (DemoRuntime demo = new DemoConfiguration().start(clock)) {
            UpdateId missing = new UpdateId(UUID.randomUUID());
            demo.comparisonOutbox().saveComparisonOutboxMessage(missing);
            IllegalStateException error = assertThrows(IllegalStateException.class, demo::drainMessages);
            assertTrue(error.getMessage().contains(missing.value().toString()));
            assertEquals(OutboxStatus.FAILED,
                    demo.comparisonOutbox().getComparisonOutboxMessageByUpdateId(missing).outboxStatus());
            assertTrue(demo.bus().failed().isEmpty());
        }
    }

    @Test
    void propagatesTheOriginalConsumerFailureBeforeReadingPrices() {
        try (DemoRuntime demo = new DemoConfiguration().start(clock)) {
            IllegalArgumentException failure = new IllegalArgumentException("수신 실패");
            demo.bus().subscribe(String.class, message -> { throw failure; });
            demo.bus()
                    .enqueue(
                            new MessageEnvelope<>(
                                    UUID.randomUUID(), UUID.randomUUID(), null, "입력"));
            assertSame(failure, assertThrows(IllegalArgumentException.class, demo::drainMessages));
        }
    }

    @Test
    void keepsTheEarlierSpreadAfterThePurchaseMovesToAnotherSize() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(
                    0,
                    PriceWalkthrough.run(
                            new String[] {"sale-before-resize", "96000", "131000"}, out));
        }
        String trace = bytes.toString(StandardCharsets.UTF_8);
        int held = trace.indexOf("승인 요청은 보류");
        int sale = trace.indexOf("260 사이즈 판매가  →  승인");
        int correction = trace.indexOf("정정 요청  →  승인");
        int cancelled = trace.indexOf("뒤늦게 도착한 첫 요청  →  취소 완료");
        assertTrue(held >= 0 && held < sale && sale < correction && correction < cancelled, trace);
        assertTrue(trace.contains("정정 전 260 사이즈  →  차액 1건"), trace);
        assertTrue(trace.contains("취소 후 260 사이즈 구매가  →  활성 가격 없음"), trace);
        assertTrue(trace.indexOf("정정 전 · 기존  판매 131,000원") > cancelled, trace);
        assertTrue(trace.contains("차액 이력 1건 · 새 기록 0건"), trace);
        assertTrue(trace.contains("265 사이즈  →  차액 1건"), trace);
        assertEquals(2, trace.lines().filter(line ->
                line.contains("판매 131,000원 − 구매 96,000원 = 차액 35,000원")).count(), trace);
    }

    @Test
    void closingAnotherRunKeepsTheFirstRunsCollectionAndMessagesIsolated() {
        CollectionId id = new CollectionId(UUID.randomUUID());
        CollectionCommand command =
                CollectionApplicationService.CollectionCommand.builder()
                        .flowId(UUID.randomUUID())
                        .collectionId(id)
                        .marketCode("구매")
                        .marketProductCode("001")
                        .tradeType(TradeType.BUYING)
                        .price(BigDecimal.TEN)
                        .collectedAt(now)
                        .validUntil(now.plusSeconds(30))
                        .build();
        try (DemoRuntime first = new DemoConfiguration().start(clock)) {
            first.collection().collect(command);
            first.collection()
                    .updateItem(
                            CollectionApplicationService.UpdateItemCommand.builder()
                                    .flowId(command.flowId())
                                    .collectionId(id)
                                    .itemId(new ItemId(UUID.randomUUID()))
                                    .build());
            first.bus().enqueue(first.holdNext(ApprovalRequest.class));
            try (DemoRuntime second = new DemoConfiguration().start(clock)) {
                assertTrue(second.collection().findCollection(id).isEmpty());
                assertTrue(second.bus().poll().isEmpty());
            }
            assertEquals(1, first.collection().findCollection(id).orElseThrow().revision());
            first.drainMessages();
            ReplacementId replacement = first.replacements()
                    .findByFlowId(command.flowId())
                    .orElseThrow();
            assertEquals(ReplacementStatus.APPROVED, first.replacements().findById(replacement).orElseThrow().status());
        }
    }

    @Test
    void identifiesWhichPurchasePriceNeedsCorrectionBeforeStartingTheDemo() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(
                    2,
                    PriceWalkthrough.run(
                            new String[] {"history", "100000", "120,000", "150000"}, output));
            assertTrue(bytes.toString(StandardCharsets.UTF_8).startsWith("새 구매가 오류"));
            bytes.reset();
            assertEquals(
                    2,
                    PriceWalkthrough.run(
                            new String[] {"markets", "100000", "0", "150000"}, output));
            assertTrue(bytes.toString(StandardCharsets.UTF_8).startsWith("추가 시장 구매가 오류"));
        }
    }

    @Test
    void showsTheExpiredPurchaseStillRecordedInTheMarket() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(
                    0, PriceWalkthrough.run(new String[] {"expired", "95000", "132000"}, output));
        }
        String trace = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(trace.contains("95,000원 수집  (유효 종료 12:00)"), trace);
        assertTrue(trace.contains("시장에 남은 260 사이즈 구매가  →  95,000원"), trace);
        assertTrue(trace.contains("260 사이즈  →  차액 0건"), trace);
    }

    @Test
    void delayingOnlyTheFirstApprovalPreservesTheNewerPriceAndSpread() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            PriceWalkthrough.run(new String[]{"order", "95000", "103000", "132000"}, out);
            String ordered = bytes.toString(StandardCharsets.UTF_8);
            bytes.reset();
            PriceWalkthrough.run(new String[]{"late", "95000", "103000", "132000"}, out);
            String delayed = bytes.toString(StandardCharsets.UTF_8);

            List<String> observations =
                    ordered.lines()
                            .filter(line -> line.contains("원 수집"))
                            .toList();
            assertEquals(3, observations.size());
            assertEquals(
                    observations, delayed.lines()
                            .filter(line -> line.contains("원 수집"))
                            .toList());
            assertTrue(ordered.contains("첫 요청  →  승인"));
            assertTrue(ordered.contains("두 번째 요청  →  승인"));
            assertTrue(delayed.contains("새 요청  →  승인"));
            assertTrue(delayed.contains("뒤늦게 도착한 첫 요청  →  취소 완료"));
            assertTrue(ordered.contains("승인 후 260 사이즈 구매가  →  103,000원"));
            assertTrue(delayed.contains("취소 후 260 사이즈 구매가  →  103,000원"));
            for (String trace : new String[]{ordered, delayed}) {
                assertTrue(trace.contains("260 사이즈  →  차액 1건"), trace);
                assertTrue(trace.contains("판매 132,000원 − 구매 103,000원 = 차액 29,000원"), trace);
            }
        }
    }
}
