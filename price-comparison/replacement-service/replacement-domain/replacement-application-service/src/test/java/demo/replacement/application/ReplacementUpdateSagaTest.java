package demo.replacement.application;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import demo.outbox.OutboxStatus;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxHelper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.UpdateResponse;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainServiceImpl;
import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.replacement.domain.valueobject.ReplacementStatus;
import demo.saga.SagaStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReplacementUpdateSagaTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final Replacement replacement = Replacement.builder().productId(new ProductId(UUID.randomUUID()))
            .collectionId(new CollectionId(UUID.randomUUID())).revision(2).marketCode("시장")
            .tradeType(TradeType.SELLING).itemId(new ItemId(UUID.randomUUID())).price(new Money(BigDecimal.TEN))
            .collectedAt(now.minusSeconds(20)).validUntil(now.plusSeconds(20)).failureMessages(List.of()).build();
    private final ReplacementDomainServiceImpl domain = new ReplacementDomainServiceImpl(clock);
    private final ReplacementRepository repository = mock(ReplacementRepository.class);
    private final MarketOutboxHelper market = mock(MarketOutboxHelper.class);
    private final CollectionOutboxHelper collection = mock(CollectionOutboxHelper.class);
    private final ReplacementUpdateSaga saga = new ReplacementUpdateSaga(repository, market, collection,
            domain, new ReplacementDataMapper());
    private final UUID sagaId = UUID.randomUUID();
    private final UUID updateId = UUID.randomUUID();
    private final UUID flow = UUID.randomUUID();

    private MarketOutboxMessage original(SagaStatus status, UUID change) {
        domain.createReplacement(replacement);
        when(repository.getById(replacement.replacementId())).thenReturn(replacement);
        var request = new MarketOutboxMessage(UUID.randomUUID(), flow, sagaId, replacement.replacementId().value(),
                now, MarketOutboxMessage.UPDATE, "{}", change, status, OutboxStatus.COMPLETED);
        when(market.getSaga(sagaId, MarketOutboxMessage.UPDATE)).thenReturn(request);
        return request;
    }

    @Test
    void firstFailureEndsWithoutCompensatingTheMarket() {
        var request = original(SagaStatus.STARTED, null);
        saga.rollback(new UpdateResponse(sagaId, replacement.replacementId(), null, UpdateStatus.FAILED, List.of("실패")));
        assertEquals(ReplacementStatus.CANCELLED, replacement.status());
        assertEquals(List.of("실패"), replacement.failureMessages());
        verify(repository).save(replacement);
        verify(market).updateSaga(request, SagaStatus.COMPENSATED, null);
        verify(market, never()).saveCancellationOutboxMessage(any(), any(), any(), any());
        verifyNoInteractions(collection);
    }

    @Test
    void duplicateAndConflictingChangesAreDistinct() {
        original(SagaStatus.PROCESSING, updateId);
        saga.process(new UpdateResponse(sagaId, replacement.replacementId(), updateId, UpdateStatus.COMPLETED, List.of()));
        assertThrows(ReplacementDomainException.class, () -> saga.process(new UpdateResponse(
                sagaId, replacement.replacementId(), UUID.randomUUID(), UpdateStatus.COMPLETED, List.of())));
        verify(repository, never()).save(any());
        verifyNoInteractions(collection);
    }

    @Test
    void completesAllThreeRecordsAndIgnoresRepeatedCancellation() {
        var request = original(SagaStatus.COMPENSATING, updateId);
        domain.updateReplacement(replacement);
        domain.startReplacementCancellation(replacement, List.of("거절"));
        var cancellation = new MarketOutboxMessage(UUID.randomUUID(), flow, sagaId, request.replacementId(), now,
                MarketOutboxMessage.CANCELLATION, "{}", null, SagaStatus.COMPENSATING, OutboxStatus.COMPLETED);
        var approval = new CollectionOutboxMessage(UUID.randomUUID(), flow, sagaId, request.replacementId(), now,
                CollectionOutboxMessage.APPROVAL, "{}", SagaStatus.COMPENSATING, OutboxStatus.COMPLETED);
        when(market.getSaga(sagaId, MarketOutboxMessage.CANCELLATION)).thenReturn(cancellation);
        when(collection.getSaga(sagaId)).thenReturn(approval);
        var response = new UpdateResponse(sagaId, replacement.replacementId(), updateId, UpdateStatus.CANCELLED, List.of());
        saga.rollback(response);
        assertEquals(List.of("거절"), replacement.failureMessages());
        verify(market).updateSaga(request, SagaStatus.COMPENSATED, updateId);
        verify(market).updateSaga(cancellation, SagaStatus.COMPENSATED, null);
        verify(collection).updateSaga(approval, SagaStatus.COMPENSATED);
        when(market.getSaga(sagaId, MarketOutboxMessage.UPDATE)).thenReturn(request.withSaga(SagaStatus.COMPENSATED, updateId));
        when(market.getSaga(sagaId, MarketOutboxMessage.CANCELLATION)).thenReturn(cancellation.withSaga(SagaStatus.COMPENSATED, null));
        when(collection.getSaga(sagaId)).thenReturn(approval.withSaga(SagaStatus.COMPENSATED));
        saga.rollback(response);
        verify(repository).save(replacement);
        assertEquals(ReplacementStatus.CANCELLED, replacement.status());
    }

    @Test
    void acceptsMatchingFailureReplayAfterMarketRejection() {
        original(SagaStatus.COMPENSATED, updateId);
        when(collection.findSaga(sagaId)).thenReturn(Optional.empty());

        saga.rollback(new UpdateResponse(sagaId, replacement.replacementId(), updateId,
                UpdateStatus.FAILED, List.of("오래된 가격")));
        assertThrows(ReplacementDomainException.class, () -> saga.process(new UpdateResponse(
                sagaId, replacement.replacementId(), updateId, UpdateStatus.COMPLETED, List.of())));
        assertThrows(ReplacementDomainException.class, () -> saga.rollback(new UpdateResponse(
                sagaId, replacement.replacementId(), UUID.randomUUID(), UpdateStatus.FAILED, List.of("오래된 가격"))));
        verifyNoInteractions(repository);
        verify(market, never()).updateSaga(any(), any(), any());
        verify(collection, never()).saveApprovalOutboxMessage(any(), any(), any(), any());
    }

    @Test
    void acceptsCompletionReplayAfterCompensatingAnApprovalRefusal() {
        var request = original(SagaStatus.COMPENSATED, updateId);
        var approval = new CollectionOutboxMessage(UUID.randomUUID(), flow, sagaId, request.replacementId(), now,
                CollectionOutboxMessage.APPROVAL, "{}", SagaStatus.COMPENSATED, OutboxStatus.COMPLETED);
        when(collection.findSaga(sagaId)).thenReturn(Optional.of(approval));

        saga.process(new UpdateResponse(sagaId, replacement.replacementId(), updateId, UpdateStatus.COMPLETED, List.of()));
        assertThrows(ReplacementDomainException.class, () -> saga.rollback(new UpdateResponse(
                sagaId, replacement.replacementId(), updateId, UpdateStatus.FAILED, List.of("오래된 가격"))));
        verifyNoInteractions(repository);
        verify(market, never()).updateSaga(any(), any(), any());
        verify(collection, never()).saveApprovalOutboxMessage(any(), any(), any(), any());
    }

    @Test
    void rejectsCancellationForAnotherPriceChangeBeforeClosingAnyRequest() {
        original(SagaStatus.COMPENSATING, updateId);
        domain.updateReplacement(replacement);
        domain.startReplacementCancellation(replacement, List.of("승인 거절"));
        var other = new UpdateResponse(sagaId, replacement.replacementId(), UUID.randomUUID(),
                UpdateStatus.CANCELLED, List.of());

        assertThrows(ReplacementDomainException.class, () -> saga.rollback(other));

        assertEquals(ReplacementStatus.CANCELLING, replacement.status());
        assertEquals(List.of("승인 거절"), replacement.failureMessages());
        verifyNoInteractions(repository, collection);
        verify(market, never()).updateSaga(any(), any(), any());
    }
}
