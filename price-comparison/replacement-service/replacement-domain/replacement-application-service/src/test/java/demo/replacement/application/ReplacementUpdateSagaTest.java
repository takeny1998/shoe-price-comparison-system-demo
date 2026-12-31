package demo.replacement.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.model.market.UpdateCancellationEventPayload;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxHelper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.ApprovalResponse;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.UpdateResponse;
import demo.replacement.application.ports.output.repository.CollectionOutboxRepository;
import demo.replacement.application.ports.output.repository.MarketOutboxRepository;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainServiceImpl;
import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.exception.ReplacementDomainException;
import demo.replacement.domain.valueobject.ReplacementStatus;
import demo.saga.SagaStatus;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

class ReplacementUpdateSagaTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final Replacement replacement = Replacement.builder().productId(new ProductId(UUID.randomUUID()))
            .collectionId(new CollectionId(UUID.randomUUID())).revision(2).marketCode("시장")
            .tradeType(TradeType.SELLING).itemId(new ItemId(UUID.randomUUID())).price(new Money(BigDecimal.TEN))
            .period(new PriceValidityPeriod(now.minusSeconds(20), now.plusSeconds(20)))
                    .failureMessages(List.of()).build();
    private final ReplacementDomainServiceImpl domain = new ReplacementDomainServiceImpl(clock);
    private final ReplacementRepository repository = mock(ReplacementRepository.class);
    private final MarketOutboxRepository market = mock(MarketOutboxRepository.class);
    private final CollectionOutboxRepository collection = mock(CollectionOutboxRepository.class);
    private final ReplacementUpdateSaga saga = new ReplacementUpdateSaga(repository,
            new MarketOutboxHelper(market), new CollectionOutboxHelper(collection),
            domain, new ReplacementDataMapper());
    private final UUID sagaId = UUID.randomUUID();
    private final UUID updateId = UUID.randomUUID();
    private final UUID flow = UUID.randomUUID();

    private MarketOutboxMessage original(SagaStatus status, UUID change) {
        domain.createReplacement(replacement);
        when(repository.getById(replacement.replacementId())).thenReturn(replacement);
        MarketOutboxMessage request =
                MarketOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flow)
                        .sagaId(sagaId)
                        .replacementId(replacement.replacementId().value())
                        .createdAt(now)
                        .type(MarketOutboxMessage.UPDATE)
                        .payload("{}")
                        .updateId(change)
                        .sagaStatus(status)
                        .outboxStatus(OutboxStatus.COMPLETED)
                        .build();
        when(market.findBySagaIdAndType(sagaId, MarketOutboxMessage.UPDATE)).thenReturn(Optional.of(request));
        return request;
    }

    @Test
    void firstFailureEndsWithoutCompensatingTheMarket() {
        MarketOutboxMessage request = original(SagaStatus.STARTED, null);
        saga.rollback(
                UpdateResponse.builder()
                        .sagaId(sagaId)
                        .replacementId(replacement.replacementId())
                        .updateId(null)
                        .status(UpdateStatus.FAILED)
                        .failures(List.of("실패"))
                        .build());
        assertEquals(ReplacementStatus.CANCELLED, replacement.status());
        assertEquals(List.of("실패"), replacement.failureMessages());
        verify(repository).save(replacement);
        verify(market).save(request.withSaga(SagaStatus.COMPENSATED, null));
        verify(market, never()).save(argThat(m -> m.type().equals(MarketOutboxMessage.CANCELLATION)));
        verifyNoInteractions(collection);
    }

    @Test
    void duplicateAndConflictingChangesAreDistinct() {
        original(SagaStatus.PROCESSING, updateId);
        saga.process(
                UpdateResponse.builder()
                        .sagaId(sagaId)
                        .replacementId(replacement.replacementId())
                        .updateId(updateId)
                        .status(UpdateStatus.COMPLETED)
                        .failures(List.of())
                        .build());
        assertThrows(
                ReplacementDomainException.class,
                () ->
                        saga.process(
                                UpdateResponse.builder()
                                        .sagaId(sagaId)
                                        .replacementId(replacement.replacementId())
                                        .updateId(UUID.randomUUID())
                                        .status(UpdateStatus.COMPLETED)
                                        .failures(List.of())
                                        .build()));
        verify(repository, never()).save(any());
        verifyNoInteractions(collection);
    }

    @Test
    void completesAllThreeRecordsAndIgnoresRepeatedCancellation() {
        MarketOutboxMessage request = original(SagaStatus.COMPENSATING, updateId);
        domain.recordPriceApplied(replacement);
        domain.startReplacementCancellation(replacement, List.of("거절"));
        MarketOutboxMessage cancellation =
                MarketOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flow)
                        .sagaId(sagaId)
                        .replacementId(request.replacementId())
                        .createdAt(now)
                        .type(MarketOutboxMessage.CANCELLATION)
                        .payload("{}")
                        .updateId(null)
                        .sagaStatus(SagaStatus.COMPENSATING)
                        .outboxStatus(OutboxStatus.COMPLETED)
                        .build();
        CollectionOutboxMessage approval =
                CollectionOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flow)
                        .sagaId(sagaId)
                        .replacementId(request.replacementId())
                        .createdAt(now)
                        .type(CollectionOutboxMessage.APPROVAL)
                        .payload("{}")
                        .sagaStatus(SagaStatus.COMPENSATING)
                        .outboxStatus(OutboxStatus.COMPLETED)
                        .build();
        when(market.findBySagaIdAndType(sagaId, MarketOutboxMessage.CANCELLATION))
                .thenReturn(Optional.of(cancellation));
        when(collection.findBySagaIdAndType(sagaId, CollectionOutboxMessage.APPROVAL))
                .thenReturn(Optional.of(approval));
        UpdateResponse response =
                UpdateResponse.builder()
                        .sagaId(sagaId)
                        .replacementId(replacement.replacementId())
                        .updateId(updateId)
                        .status(UpdateStatus.CANCELLED)
                        .failures(List.of())
                        .build();
        saga.rollback(response);
        assertEquals(List.of("거절"), replacement.failureMessages());
        verify(market).save(request.withSaga(SagaStatus.COMPENSATED, updateId));
        verify(market).save(cancellation.withSaga(SagaStatus.COMPENSATED, null));
        verify(collection).save(approval.withSaga(SagaStatus.COMPENSATED));
        when(market.findBySagaIdAndType(sagaId, MarketOutboxMessage.UPDATE))
                .thenReturn(Optional.of(request.withSaga(SagaStatus.COMPENSATED, updateId)));
        when(market.findBySagaIdAndType(sagaId, MarketOutboxMessage.CANCELLATION))
                .thenReturn(Optional.of(cancellation.withSaga(SagaStatus.COMPENSATED, null)));
        when(collection.findBySagaIdAndType(sagaId, CollectionOutboxMessage.APPROVAL))
                .thenReturn(Optional.of(approval.withSaga(SagaStatus.COMPENSATED)));
        saga.rollback(response);
        verify(repository).save(replacement);
        assertEquals(ReplacementStatus.CANCELLED, replacement.status());
    }

    @Test
    void acceptsMatchingFailureReplayAfterMarketRejection() {
        original(SagaStatus.COMPENSATED, updateId);
        when(collection.findBySagaIdAndType(sagaId, CollectionOutboxMessage.APPROVAL)).thenReturn(Optional.empty());

        saga.rollback(
                UpdateResponse.builder()
                        .sagaId(sagaId)
                        .replacementId(replacement.replacementId())
                        .updateId(updateId)
                        .status(UpdateStatus.FAILED)
                        .failures(List.of("오래된 가격"))
                        .build());
        assertThrows(
                ReplacementDomainException.class,
                () ->
                        saga.process(
                                UpdateResponse.builder()
                                        .sagaId(sagaId)
                                        .replacementId(replacement.replacementId())
                                        .updateId(updateId)
                                        .status(UpdateStatus.COMPLETED)
                                        .failures(List.of())
                                        .build()));
        assertThrows(
                ReplacementDomainException.class,
                () ->
                        saga.rollback(
                                UpdateResponse.builder()
                                        .sagaId(sagaId)
                                        .replacementId(replacement.replacementId())
                                        .updateId(UUID.randomUUID())
                                        .status(UpdateStatus.FAILED)
                                        .failures(List.of("오래된 가격"))
                                        .build()));
        verifyNoInteractions(repository);
        verify(market, never()).save(any());
        verify(collection, never()).save(any());
    }

    @Test
    void acceptsCompletionReplayAfterCompensatingAnApprovalRefusal() {
        MarketOutboxMessage request = original(SagaStatus.COMPENSATED, updateId);
        CollectionOutboxMessage approval =
                CollectionOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flow)
                        .sagaId(sagaId)
                        .replacementId(request.replacementId())
                        .createdAt(now)
                        .type(CollectionOutboxMessage.APPROVAL)
                        .payload("{}")
                        .sagaStatus(SagaStatus.COMPENSATED)
                        .outboxStatus(OutboxStatus.COMPLETED)
                        .build();
        when(collection.findBySagaIdAndType(sagaId, CollectionOutboxMessage.APPROVAL))
                .thenReturn(Optional.of(approval));

        saga.process(
                UpdateResponse.builder()
                        .sagaId(sagaId)
                        .replacementId(replacement.replacementId())
                        .updateId(updateId)
                        .status(UpdateStatus.COMPLETED)
                        .failures(List.of())
                        .build());
        assertThrows(
                ReplacementDomainException.class,
                () ->
                        saga.rollback(
                                UpdateResponse.builder()
                                        .sagaId(sagaId)
                                        .replacementId(replacement.replacementId())
                                        .updateId(updateId)
                                        .status(UpdateStatus.FAILED)
                                        .failures(List.of("오래된 가격"))
                                        .build()));
        verifyNoInteractions(repository);
        verify(market, never()).save(any());
        verify(collection, never()).save(any());
    }

    @Test
    void rejectsCancellationForAnotherPriceChangeBeforeClosingAnyRequest() {
        original(SagaStatus.COMPENSATING, updateId);
        domain.recordPriceApplied(replacement);
        domain.startReplacementCancellation(replacement, List.of("승인 거절"));
        UpdateResponse other =
                UpdateResponse.builder()
                        .sagaId(sagaId)
                        .replacementId(replacement.replacementId())
                        .updateId(UUID.randomUUID())
                        .status(UpdateStatus.CANCELLED)
                        .failures(List.of())
                        .build();

        assertThrows(ReplacementDomainException.class, () -> saga.rollback(other));

        assertEquals(ReplacementStatus.CANCELLING, replacement.status());
        assertEquals(List.of("승인 거절"), replacement.failureMessages());
        verifyNoInteractions(repository, collection);
        verify(market, never()).save(any());
    }

    @Test
    void refusedApprovalRequestsOneCancellationForTheOriginalReplacementEvenOnReplay() {
        MarketOutboxMessage update = original(SagaStatus.PROCESSING, updateId);
        domain.recordPriceApplied(replacement);
        CollectionOutboxMessage approval =
                CollectionOutboxMessage.builder()
                        .messageId(UUID.randomUUID())
                        .flowId(flow)
                        .sagaId(sagaId)
                        .replacementId(update.replacementId())
                        .createdAt(now)
                        .type(CollectionOutboxMessage.APPROVAL)
                        .payload("{}")
                        .sagaStatus(SagaStatus.PROCESSING)
                        .outboxStatus(OutboxStatus.COMPLETED)
                        .build();
        MarketOutboxMessage cancelling = update.withSaga(SagaStatus.COMPENSATING, updateId);
        CollectionOutboxMessage refused = approval.withSaga(SagaStatus.COMPENSATING);
        when(market.findBySagaIdAndType(sagaId, MarketOutboxMessage.UPDATE))
                .thenReturn(Optional.of(update), Optional.of(cancelling));
        when(collection.findBySagaIdAndType(sagaId, CollectionOutboxMessage.APPROVAL))
                .thenReturn(Optional.of(approval), Optional.of(refused));
        ReplacementApprovalSaga approvals = new ReplacementApprovalSaga(repository, new MarketOutboxHelper(market),
                new CollectionOutboxHelper(collection), domain, new ReplacementDataMapper());
        ApprovalResponse response =
                ApprovalResponse.builder()
                        .sagaId(sagaId)
                        .replacementId(replacement.replacementId())
                        .approved(false)
                        .failures(List.of("새 수집 도착"))
                        .build();

        approvals.rollback(response);
        approvals.rollback(response);

        assertEquals(ReplacementStatus.CANCELLING, replacement.status());
        assertEquals(response.failures(), replacement.failureMessages());
        verify(repository).save(replacement);
        verify(collection).save(refused);
        verify(market).save(cancelling);
        verify(market).save(argThat(message -> message.type().equals(MarketOutboxMessage.CANCELLATION)
                && message.flowId().equals(flow) && message.sagaId().equals(sagaId)
                && message.sagaStatus() == SagaStatus.COMPENSATING && message.outboxStatus() == OutboxStatus.STARTED
                && OutboxJson.read(message.payload(), UpdateCancellationEventPayload.class)
                        .replacementId().equals(update.replacementId())));
        verify(market, times(2)).save(any());
    }
}
