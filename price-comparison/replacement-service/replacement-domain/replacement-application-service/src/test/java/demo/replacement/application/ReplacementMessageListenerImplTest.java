package demo.replacement.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.common.domain.valueobject.UpdateStatus;
import demo.outbox.OutboxStatus;
import demo.replacement.application.mapper.ReplacementDataMapper;
import demo.replacement.application.outbox.model.collection.CollectionOutboxMessage;
import demo.replacement.application.outbox.model.market.MarketOutboxMessage;
import demo.replacement.application.outbox.scheduler.collection.CollectionOutboxHelper;
import demo.replacement.application.outbox.scheduler.market.MarketOutboxHelper;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.ApprovalResponse;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener.UpdateResponse;
import demo.replacement.application.ports.output.repository.CollectionOutboxRepository;
import demo.replacement.application.ports.output.repository.MarketOutboxRepository;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.domain.ReplacementDomainServiceImpl;
import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.valueobject.ReplacementStatus;
import demo.saga.SagaStatus;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.validation.beanvalidation.MethodValidationInterceptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

class ReplacementMessageListenerImplTest {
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
    private final UUID sagaId = UUID.randomUUID();
    private final UUID flow = UUID.randomUUID();

    private ReplacementMessageListener listener(ValidatorFactory factory) {
        ReplacementDataMapper mapper = new ReplacementDataMapper();
        MarketOutboxHelper prices = new MarketOutboxHelper(market);
        CollectionOutboxHelper approvals = new CollectionOutboxHelper(collection);
        ReplacementMessageListenerImpl target = new ReplacementMessageListenerImpl(repository, domain, mapper, prices,
                new ReplacementUpdateSaga(repository, prices, approvals, domain, mapper),
                new ReplacementApprovalSaga(repository, prices, approvals, domain, mapper));
        ProxyFactory proxy = new ProxyFactory(target);
        proxy.addAdvice(new MethodValidationInterceptor(factory.getValidator()));
        return (ReplacementMessageListener) proxy.getProxy();
    }

    @Test
    void onlyFailureCanOmitUpdateIdentity() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            ReplacementMessageListener listener = listener(factory);
            domain.createReplacement(replacement);
            ReplacementId id = replacement.replacementId();
            assertThrows(
                    ConstraintViolationException.class,
                    () ->
                            listener.onUpdateResponse(
                                    UpdateResponse.builder()
                                            .sagaId(sagaId)
                                            .replacementId(id)
                                            .updateId(null)
                                            .status(UpdateStatus.COMPLETED)
                                            .failures(List.of())
                                            .build()));
            assertThrows(
                    ConstraintViolationException.class,
                    () ->
                            listener.onUpdateResponse(
                                    UpdateResponse.builder()
                                            .sagaId(sagaId)
                                            .replacementId(id)
                                            .updateId(null)
                                            .status(UpdateStatus.CANCELLED)
                                            .failures(List.of())
                                            .build()));
            verifyNoInteractions(market, collection, repository);
            MarketOutboxMessage request =
                    MarketOutboxMessage.builder()
                            .messageId(UUID.randomUUID())
                            .flowId(flow)
                            .sagaId(sagaId)
                            .replacementId(id.value())
                            .createdAt(now)
                            .type(MarketOutboxMessage.UPDATE)
                            .payload("{}")
                            .updateId(null)
                            .sagaStatus(SagaStatus.STARTED)
                            .outboxStatus(OutboxStatus.COMPLETED)
                            .build();
            when(market.findBySagaIdAndType(sagaId, MarketOutboxMessage.UPDATE)).thenReturn(Optional.of(request));
            when(repository.getById(id)).thenReturn(replacement);
            UpdateResponse failed =
                    UpdateResponse.builder()
                            .sagaId(sagaId)
                            .replacementId(id)
                            .updateId(null)
                            .status(UpdateStatus.FAILED)
                            .failures(List.of("초기화 거절"))
                            .build();
            listener.onUpdateResponse(failed);
            assertEquals(ReplacementStatus.CANCELLED, replacement.status());
            assertEquals(failed.failures(), replacement.failureMessages());
            verify(market).save(request.withSaga(SagaStatus.COMPENSATED, null));
            verify(repository).save(replacement);
            verifyNoInteractions(collection);
        }
    }

    @Test
    void rejectsMissingReasonsButAcceptsAnEmptyListForApproval() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            ReplacementMessageListener listener = listener(factory);
            domain.createReplacement(replacement);
            ReplacementId id = replacement.replacementId();
            assertThrows(
                    ConstraintViolationException.class,
                    () ->
                            listener.onUpdateResponse(
                                    UpdateResponse.builder()
                                            .sagaId(sagaId)
                                            .replacementId(id)
                                            .updateId(null)
                                            .status(UpdateStatus.FAILED)
                                            .failures(null)
                                            .build()));
            assertThrows(ConstraintViolationException.class, () -> listener.onApprovalResponse(
                    ApprovalResponse.builder().sagaId(sagaId).replacementId(id).approved(true).failures(null).build()));
            verifyNoInteractions(market, collection, repository);
            domain.recordPriceApplied(replacement);
            MarketOutboxMessage request =
                    MarketOutboxMessage.builder()
                            .messageId(UUID.randomUUID())
                            .flowId(flow)
                            .sagaId(sagaId)
                            .replacementId(id.value())
                            .createdAt(now)
                            .type(MarketOutboxMessage.UPDATE)
                            .payload("{}")
                            .updateId(UUID.randomUUID())
                            .sagaStatus(SagaStatus.PROCESSING)
                            .outboxStatus(OutboxStatus.COMPLETED)
                            .build();
            CollectionOutboxMessage approval =
                    CollectionOutboxMessage.builder()
                            .messageId(UUID.randomUUID())
                            .flowId(flow)
                            .sagaId(sagaId)
                            .replacementId(id.value())
                            .createdAt(now)
                            .type(CollectionOutboxMessage.APPROVAL)
                            .payload("{}")
                            .sagaStatus(SagaStatus.PROCESSING)
                            .outboxStatus(OutboxStatus.COMPLETED)
                            .build();
            when(market.findBySagaIdAndType(sagaId, MarketOutboxMessage.UPDATE)).thenReturn(Optional.of(request));
            when(collection.findBySagaIdAndType(sagaId, CollectionOutboxMessage.APPROVAL))
                    .thenReturn(Optional.of(approval));
            when(repository.getById(id)).thenReturn(replacement);
            ApprovalResponse approved =
                    ApprovalResponse.builder()
                            .sagaId(sagaId)
                            .replacementId(id)
                            .approved(true)
                            .failures(List.of())
                            .build();
            listener.onApprovalResponse(approved);
            assertEquals(ReplacementStatus.APPROVED, replacement.status());
            verify(repository).save(replacement);
            verify(collection).save(approval.withSaga(SagaStatus.SUCCEEDED));
            verify(market).save(argThat(message -> message.type().equals(MarketOutboxMessage.CONFIRM)
                    && message.sagaId().equals(sagaId) && message.replacementId().equals(id.value())));
        }
    }

    @Test
    void inconsistentOutcomesNeverReachSagaStorage() {
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            ReplacementMessageListener port = listener(factory);
            ReplacementId id = new ReplacementId(UUID.randomUUID());
            for (UpdateStatus status : UpdateStatus.values()) {
                List<String> reasons = status == UpdateStatus.FAILED ? List.of() : List.of("거절");
                UpdateResponse invalid =
                        UpdateResponse.builder()
                                .sagaId(sagaId)
                                .replacementId(id)
                                .updateId(UUID.randomUUID())
                                .status(status)
                                .failures(reasons)
                                .build();
                assertThrows(ConstraintViolationException.class, () -> port.onUpdateResponse(invalid));
            }
            assertThrows(
                    ConstraintViolationException.class,
                    () ->
                            port.onApprovalResponse(
                                    ApprovalResponse.builder()
                                            .sagaId(sagaId)
                                            .replacementId(id)
                                            .approved(true)
                                            .failures(List.of("거절"))
                                            .build()));
            assertThrows(
                    ConstraintViolationException.class,
                    () ->
                            port.onApprovalResponse(
                                    ApprovalResponse.builder()
                                            .sagaId(sagaId)
                                            .replacementId(id)
                                            .approved(false)
                                            .failures(List.of())
                                            .build()));
            verifyNoInteractions(repository, market, collection);
        }
    }
}
