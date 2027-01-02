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
import demo.market.application.ports.input.service.ProfitApplicationService;
import demo.market.application.ports.input.service.ProfitApplicationService.ProfitFindResult;
import demo.market.application.ports.input.service.ProfitApplicationService.ProfitQuery;
import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;
import demo.replacement.application.ports.input.service.ReplacementApplicationService.ReplacementResult;
import demo.replacement.domain.valueobject.ReplacementStatus;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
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
            ProfitQuery query = new ProfitApplicationService.ProfitQuery(item);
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
            assertTrue(demo.profits().find(new ProfitApplicationService.ProfitQuery(size260)).isEmpty());
            List<ProfitFindResult> results = demo.profits().find(new ProfitApplicationService.ProfitQuery(size265));
            assertEquals(1, results.size());
            assertEquals(new Money(BigDecimal.valueOf(50000)), results.getFirst().amount());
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
}
