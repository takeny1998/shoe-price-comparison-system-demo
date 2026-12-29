package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.common.messaging.CollectionMessages.ApprovalRequest;
import demo.common.messaging.MarketMessages.CancellationRequest;
import demo.common.messaging.MarketMessages.UpdateResponse;
import demo.common.messaging.MessageEnvelope;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;
import demo.replacement.domain.valueobject.ReplacementStatus;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DemoRuntimeTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    @Test
    void runsBothMarketsAndPublishesTheOriginalPrices() {
        try (var demo = new DemoConfiguration().start(clock)) {
            var item = new ItemId(UUID.randomUUID());
            var query = new ProfitQueryHandler.ProfitQuery(item);
            for (var type : List.of(TradeType.BUYING, TradeType.SELLING)) {
                var buying = type == TradeType.BUYING;
                var cmd = new CollectionApplicationService.CollectionCommand(UUID.randomUUID(),
                        new CollectionId(UUID.randomUUID()), new ProductMarketId(buying ? "구매" : "판매", "001"),
                        type, new Money(BigDecimal.valueOf(buying ? 100000 : 150000)), now, now.plusSeconds(30));
                var receipt = demo.collection().collect(cmd);
                demo.collection().updateItem(new CollectionApplicationService.UpdateItemCommand(
                        cmd.flowId(), receipt.collectionId(), item));
                demo.drainMessages();
                assertTrue(demo.bus().failed().isEmpty());
                if (buying) assertTrue(demo.profits().find(query).isEmpty());
            }
            var results = demo.profits().find(query);
            assertEquals(1, results.size());
            var profit = results.getFirst();
            assertEquals("구매", profit.buyingMarketCode());
            assertEquals("판매", profit.sellingMarketCode());
            assertEquals(new Money(BigDecimal.valueOf(100000)), profit.buyingPrice());
            assertEquals(new Money(BigDecimal.valueOf(150000)), profit.sellingPrice());
            assertEquals(new Money(BigDecimal.valueOf(50000)), profit.amount());
        }
    }

    @Test
    void lateApprovalCannotUndoTheCorrectedSize() {
        try (var demo = new DemoConfiguration().start(clock)) {
            var size260 = new ItemId(UUID.randomUUID());
            var size265 = new ItemId(UUID.randomUUID());
            var purchase = new CollectionApplicationService.CollectionCommand(UUID.randomUUID(),
                    new CollectionId(UUID.randomUUID()), new ProductMarketId("구매", "001"), TradeType.BUYING,
                    new Money(BigDecimal.valueOf(100000)), now.minusSeconds(10), now.plusSeconds(30));
            demo.collection().collect(purchase);
            demo.collection().updateItem(new CollectionApplicationService.UpdateItemCommand(
                    purchase.flowId(), purchase.collectionId(), size260));

            // 구매가가 시장에 반영된 뒤, 원천에 도착할 첫 승인 요청만 보류한다.
            var delayed = demo.holdNext(ApprovalRequest.class);
            var first = demo.replacements().findByFlowId(purchase.flowId()).orElseThrow();
            assertEquals(ReplacementStatus.UPDATED, demo.replacements().findById(first).orElseThrow().status());

            // 새 가격을 수집하지 않고 같은 수집의 사이즈만 정정한다.
            var correction = UUID.randomUUID();
            demo.collection().updateItem(new CollectionApplicationService.UpdateItemCommand(
                    correction, purchase.collectionId(), size265));
            demo.drainMessages();
            var second = demo.replacements().findByFlowId(correction).orElseThrow();
            assertEquals(ReplacementStatus.APPROVED, demo.replacements().findById(second).orElseThrow().status());
            var observation = demo.collection().findCollection(purchase.collectionId()).orElseThrow();
            assertEquals(2, observation.revision());
            assertEquals(size265, observation.itemId());
            assertEquals(purchase.price(), observation.price());
            assertEquals(purchase.collectedAt(), observation.collectedAt());

            demo.bus().dispatch(delayed);
            var cancellation = demo.holdNext(CancellationRequest.class);
            assertEquals(first.value(), assertInstanceOf(CancellationRequest.class, cancellation.payload()).replacementId());
            assertEquals(ReplacementStatus.CANCELLING, demo.replacements().findById(first).orElseThrow().status());
            demo.bus().dispatch(cancellation);

            var response = demo.holdNext(UpdateResponse.class);
            var compensation = assertInstanceOf(UpdateResponse.class, response.payload());
            assertEquals(first.value(), compensation.replacementId());
            assertEquals("CANCELLED", compensation.status());
            assertEquals(ReplacementStatus.CANCELLING, demo.replacements().findById(first).orElseThrow().status());
            demo.bus().dispatch(response);
            demo.drainMessages();
            var cancelled = demo.replacements().findById(first).orElseThrow();
            assertEquals(ReplacementStatus.CANCELLED, cancelled.status());
            assertEquals(List.of("수집 식별 순서가 일치하지 않습니다."), cancelled.failures());

            // 취소 뒤 두 사이즈 모두에 판매가를 넣어 실제 비교에 남은 구매가를 확인한다.
            for (var item : List.of(size260, size265)) {
                var sale = new CollectionApplicationService.CollectionCommand(UUID.randomUUID(),
                        new CollectionId(UUID.randomUUID()), new ProductMarketId("판매", item.equals(size260) ? "260" : "265"),
                        TradeType.SELLING, new Money(BigDecimal.valueOf(150000)), now, now.plusSeconds(30));
                demo.collection().collect(sale);
                demo.collection().updateItem(new CollectionApplicationService.UpdateItemCommand(
                        sale.flowId(), sale.collectionId(), item));
                demo.drainMessages();
                var saleId = demo.replacements().findByFlowId(sale.flowId()).orElseThrow();
                assertEquals(ReplacementStatus.APPROVED, demo.replacements().findById(saleId).orElseThrow().status());
            }
            assertTrue(demo.bus().failed().isEmpty());
            assertTrue(demo.profits().find(new ProfitQueryHandler.ProfitQuery(size260)).isEmpty());
            var results = demo.profits().find(new ProfitQueryHandler.ProfitQuery(size265));
            assertEquals(1, results.size());
            assertEquals(new Money(BigDecimal.valueOf(50000)), results.getFirst().amount());
        }
    }

    @Test
    void replayShowsWhichPriceSurvivesEachCancellation() {
        var bytes = new ByteArrayOutputStream();
        try (var out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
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
            assertTrue(restored.contains("판매 132,000원 − 구매 95,000원 = 차액 37,000원"));
        }
    }

    @Test
    void rejectsUnreadableSaleBeforeTheFirstPurchase() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(2, PriceWalkthrough.run(new String[]{"price", "100000", "x"}, output));
        }
        assertEquals("판매가 오류 · 쉼표 없이 1~9자리 양의 정수를 입력하세요.", bytes.toString(StandardCharsets.UTF_8).strip());
    }

    @Test
    void comparesWhenAnEarlierPurchaseArrivesAfterTheSale() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, PriceWalkthrough.run(new String[]{"sale-first", "95000", "132000"}, output));
        }
        var trace = bytes.toString(StandardCharsets.UTF_8);
        int sale = trace.indexOf("11:59:55  판매 시장  132,000원 수집");
        int waiting = trace.indexOf("구매가 도착 전  →  차액 0건");
        int purchase = trace.indexOf("11:59:30  구매 시장  95,000원 수집");
        assertTrue(sale >= 0 && waiting > sale && purchase > waiting, trace);
        assertTrue(trace.contains("260 사이즈  →  차액 1건"));
        assertTrue(trace.contains("판매 132,000원 − 구매 95,000원 = 차액 37,000원"));
    }

    @Test
    void sameProductCodeInAnotherMarketDoesNotReplaceTheFirstPurchase() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, PriceWalkthrough.run(new String[]{"markets", "97000", "114000", "140000"}, output));
        }
        var trace = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(trace.contains("260 사이즈  →  차액 2건"), trace);
        assertTrue(trace.contains("판매 140,000원 − 구매 시장 97,000원 = 차액 43,000원"), trace);
        assertTrue(trace.contains("판매 140,000원 − 추가 구매 시장 114,000원 = 차액 26,000원"), trace);
    }

    @Test
    void distinguishesRecordedProfitFromThePriceAfterAnIncrease() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, PriceWalkthrough.run(new String[]{"history", "97000", "144000", "140000"}, output));
            var trace = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(trace.contains("변경 후 260 사이즈 구매가  →  144,000원"), trace);
            assertTrue(trace.contains("차액 이력 1건 · 새 기록 0건"), trace);
            assertTrue(trace.contains("기존  판매 140,000원 − 구매 97,000원 = 차액 43,000원"), trace);
            bytes.reset();
            assertEquals(0, PriceWalkthrough.run(new String[]{"history", "97000", "114000", "140000"}, output));
            trace = bytes.toString(StandardCharsets.UTF_8);
            assertTrue(trace.contains("차액 이력 2건 · 새 기록 1건"), trace);
            assertTrue(trace.contains("기존  판매 140,000원 − 구매 97,000원 = 차액 43,000원"), trace);
            assertTrue(trace.contains("신규  판매 140,000원 − 구매 114,000원 = 차액 26,000원"), trace);
        }
    }

    @Test
    void reportsFailedComparisonInsteadOfReturningAnEmptyResult() {
        try (var demo = new DemoConfiguration().start(clock)) {
            var missing = new UpdateId(UUID.randomUUID());
            demo.comparisonOutbox().saveComparisonOutboxMessage(missing);
            var error = assertThrows(IllegalStateException.class, demo::drainMessages);
            assertTrue(error.getMessage().contains(missing.value().toString()));
            assertEquals(OutboxStatus.FAILED, demo.comparisonOutbox().getById(missing).outboxStatus());
            assertTrue(demo.bus().failed().isEmpty());
        }
    }

    @Test
    void propagatesTheOriginalConsumerFailureBeforeReadingPrices() {
        try (var demo = new DemoConfiguration().start(clock)) {
            var failure = new IllegalArgumentException("수신 실패");
            demo.bus().subscribe(String.class, message -> { throw failure; });
            demo.bus().enqueue(new MessageEnvelope<>(UUID.randomUUID(), UUID.randomUUID(), null, "입력"));
            assertSame(failure, assertThrows(IllegalArgumentException.class, demo::drainMessages));
        }
    }

    @Test
    void keepsTheEarlierSpreadAfterThePurchaseMovesToAnotherSize() {
        var bytes = new ByteArrayOutputStream();
        try (var out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, PriceWalkthrough.run(new String[]{"sale-before-resize", "96000", "131000"}, out));
        }
        var trace = bytes.toString(StandardCharsets.UTF_8);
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
        var id = new CollectionId(UUID.randomUUID());
        var command = new CollectionApplicationService.CollectionCommand(UUID.randomUUID(), id,
                new ProductMarketId("구매", "001"), TradeType.BUYING, new Money(BigDecimal.TEN), now, now.plusSeconds(30));
        try (var first = new DemoConfiguration().start(clock)) {
            first.collection().collect(command);
            first.collection().updateItem(new CollectionApplicationService.UpdateItemCommand(
                    command.flowId(), id, new ItemId(UUID.randomUUID())));
            first.bus().enqueue(first.holdNext(ApprovalRequest.class));
            try (var second = new DemoConfiguration().start(clock)) {
                assertTrue(second.collection().findCollection(id).isEmpty());
                assertTrue(second.bus().poll().isEmpty());
            }
            assertEquals(1, first.collection().findCollection(id).orElseThrow().revision());
            first.drainMessages();
            var replacement = first.replacements().findByFlowId(command.flowId()).orElseThrow();
            assertEquals(ReplacementStatus.APPROVED, first.replacements().findById(replacement).orElseThrow().status());
        }
    }

    @Test
    void identifiesWhichPurchasePriceNeedsCorrectionBeforeStartingTheDemo() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(2, PriceWalkthrough.run(new String[]{"history", "100000", "120,000", "150000"}, output));
            assertTrue(bytes.toString(StandardCharsets.UTF_8).startsWith("새 구매가 오류"));
            bytes.reset();
            assertEquals(2, PriceWalkthrough.run(new String[]{"markets", "100000", "0", "150000"}, output));
            assertTrue(bytes.toString(StandardCharsets.UTF_8).startsWith("추가 시장 구매가 오류"));
        }
    }

    @Test
    void showsTheExpiredPurchaseStillRecordedInTheMarket() {
        var bytes = new ByteArrayOutputStream();
        try (var output = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            assertEquals(0, PriceWalkthrough.run(new String[]{"expired", "95000", "132000"}, output));
        }
        var trace = bytes.toString(StandardCharsets.UTF_8);
        assertTrue(trace.contains("95,000원 수집  (유효 종료 12:00)"), trace);
        assertTrue(trace.contains("시장에 남은 260 사이즈 구매가  →  95,000원"), trace);
        assertTrue(trace.contains("260 사이즈  →  차액 0건"), trace);
    }

    @Test
    void delayingOnlyTheFirstApprovalPreservesTheNewerPriceAndSpread() {
        var bytes = new ByteArrayOutputStream();
        try (var out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            PriceWalkthrough.run(new String[]{"order", "95000", "103000", "132000"}, out);
            String ordered = bytes.toString(StandardCharsets.UTF_8);
            bytes.reset();
            PriceWalkthrough.run(new String[]{"late", "95000", "103000", "132000"}, out);
            String delayed = bytes.toString(StandardCharsets.UTF_8);

            var observations = ordered.lines().filter(line -> line.contains("원 수집")).toList();
            assertEquals(3, observations.size());
            assertEquals(observations, delayed.lines().filter(line -> line.contains("원 수집")).toList());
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
