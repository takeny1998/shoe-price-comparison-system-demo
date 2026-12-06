package demo.integration.application;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.application.mapper.IntegrationDataMapper;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Approval;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Cancellation;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Contribution;
import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage.Release;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.CreationResponse;
import demo.integration.application.outbox.scheduler.IntegrationOutboxScheduler;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class IntegrationSagaTest {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }

    private static final Instant NOW = Instant.parse("2026-12-05T03:00:00Z");
    private final WorkflowRecorder store = new WorkflowRecorder();
    private final IntegrationContributionOutboxHelper contributionOutbox = new IntegrationContributionOutboxHelper(store);
    private final ObservationOutboxHelper observationOutbox = new ObservationOutboxHelper(store);
    private final IntegrationDomainServiceImpl domain = new IntegrationDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC));
    private final IntegrationDataMapper mapper = new IntegrationDataMapper();
    private final IntegrationSagaHelper sagaHelper = new IntegrationSagaHelper(store);
    private final IntegrationMessageListenerImpl listener = new IntegrationMessageListenerImpl(store,
            new IntegrationCreateHelper(store, contributionOutbox, domain, mapper),
            new IntegrationContributionSaga(store, contributionOutbox, observationOutbox, Runnable::run, mapper, sagaHelper),
            new IntegrationApprovalSaga(store, contributionOutbox, observationOutbox, Runnable::run, domain, sagaHelper),
            VALIDATION.getValidator(), observationOutbox, Runnable::run, mapper);

    @Test
    void rejectsNonPositivePriceBeforeCreatingRoundOrTransmission() {
        final CreationRequest request = request();
        final CreationRequest invalid = new CreationRequest(request.flowId(), request.productId(),
                request.observationId(), request.revision(), request.market(), request.tradeType(), request.entryId(),
                new Money(BigDecimal.ZERO), request.observedAt(), request.validUntil());
        assertThrows(ConstraintViolationException.class, () -> listener.createIntegration(invalid));
        assertTrue(store.findByFlowId(invalid.flowId()).isEmpty());
        assertTrue(store.findByOutboxStatus(OutboxStatus.STARTED).isEmpty());
    }

    @Test
    void duplicateCreationAndResponsesProduceOneApprovalAndOneRelease() {
        final CreationRequest request = request();
        listener.createIntegration(request);
        listener.createIntegration(request);
        final IntegrationRequestOutboxMessage<?> started = store.findByOutboxStatus(OutboxStatus.STARTED).getFirst();
        assertEquals(1, store.findByOutboxStatus(OutboxStatus.STARTED).size());
        final Contribution obligation = assertInstanceOf(Contribution.class, started.payload());
        assertEquals(Optional.empty(), obligation.sellingPrice());
        assertEquals(Optional.of(request.price()), obligation.buyingPrice());
        final IntegrationId id = store.findByFlowId(request.flowId()).orElseThrow();
        assertEquals(IntegrationStatus.PENDING, store.findById(id).orElseThrow().status());
        store.updateRequestStatus(started.messageId(), OutboxStatus.COMPLETED);

        final ContributionResponse contribution = new ContributionResponse(started.sagaId(), id, UUID.randomUUID(), ContributionStatus.COMPLETED, List.of());
        listener.onContributionCompleted(contribution);
        listener.onContributionCompleted(contribution);
        final IntegrationRequestOutboxMessage<?> approval = store.findByOutboxStatus(OutboxStatus.STARTED).getFirst();
        assertEquals(1, store.findByOutboxStatus(OutboxStatus.STARTED).size());
        assertInstanceOf(Approval.class, approval.payload());
        store.updateRequestStatus(approval.messageId(), OutboxStatus.COMPLETED);

        final ApprovalResponse response = new ApprovalResponse(approval.sagaId(), id, IntegrationApprovalStatus.APPROVED, List.of());
        listener.onIntegrationApproved(response);
        listener.onIntegrationApproved(response);
        listener.onIntegrationFailed(new ApprovalResponse(approval.sagaId(), id, IntegrationApprovalStatus.FAILED, List.of()));
        assertEquals(1, store.findByOutboxStatus(OutboxStatus.STARTED).size());
        assertInstanceOf(Release.class, store.findByOutboxStatus(OutboxStatus.STARTED).getFirst().payload());
        assertEquals(IntegrationStatus.APPROVED, store.findById(id).orElseThrow().status());
    }

    @Test
    void anotherSagaStateKeepsAStartedContributionOutboxFromPublishing() {
        listener.createIntegration(request());
        final IntegrationRequestOutboxMessage<?> message = store.findByOutboxStatus(OutboxStatus.STARTED).getFirst();
        final ContributionSaga initial = store.findContributionSaga(message.sagaId()).orElseThrow();
        final List<UUID> published = new ArrayList<>();
        final IntegrationOutboxScheduler scheduler = new IntegrationOutboxScheduler(store,
                (request, callback) -> {
                    published.add(request.messageId());
                    callback.accept(request, OutboxStatus.COMPLETED);
                },
                (request, callback) -> { throw new AssertionError("승인 요청이 존재하지 않습니다."); },
                (request, callback) -> { throw new AssertionError("취소 요청이 존재하지 않습니다."); },
                (request, callback) -> { throw new AssertionError("공개 요청이 존재하지 않습니다."); },
                contributionOutbox, observationOutbox);
        store.saveContributionSaga(new ContributionSaga(initial.sagaId(), initial.flowId(), initial.integrationId(),
                initial.contributionId(), SagaStatus.COMPENSATING));
        scheduler.processOutboxMessage();
        assertTrue(published.isEmpty());
        assertEquals(List.of(message), store.findByOutboxStatus(OutboxStatus.STARTED));

        store.saveContributionSaga(initial);
        scheduler.processOutboxMessage();
        assertEquals(List.of(message.messageId()), published);
        assertTrue(store.findByOutboxStatus(OutboxStatus.STARTED).isEmpty());
        assertEquals(initial, store.findContributionSaga(message.sagaId()).orElseThrow());
    }

    @Test
    void failedApprovalWaitsForTheCorrelatedCompensationResponse() {
        final CreationRequest request = request();
        listener.createIntegration(request);
        final IntegrationRequestOutboxMessage<?> started = store.findByOutboxStatus(OutboxStatus.STARTED).getFirst();
        store.updateRequestStatus(started.messageId(), OutboxStatus.COMPLETED);
        final IntegrationId id = store.findByFlowId(request.flowId()).orElseThrow();
        final ContributionResponse contribution = new ContributionResponse(started.sagaId(), id, UUID.randomUUID(), ContributionStatus.COMPLETED, List.of());
        listener.onContributionCompleted(contribution);
        store.updateRequestStatus(store.findByOutboxStatus(OutboxStatus.STARTED).getFirst().messageId(), OutboxStatus.COMPLETED);

        final ApprovalResponse approval = new ApprovalResponse(started.sagaId(), id, IntegrationApprovalStatus.FAILED, List.of("해석 불일치"));
        listener.onIntegrationFailed(approval);
        listener.onIntegrationFailed(approval);
        listener.onIntegrationApproved(new ApprovalResponse(started.sagaId(), id, IntegrationApprovalStatus.APPROVED, List.of()));
        listener.onContributionCancelled(new ContributionResponse(started.sagaId(), id, UUID.randomUUID(), ContributionStatus.CANCELLED, List.of()));
        assertEquals(IntegrationStatus.CANCELLING, store.findById(id).orElseThrow().status());
        assertEquals(1, store.findByOutboxStatus(OutboxStatus.STARTED).size());
        assertInstanceOf(Cancellation.class, store.findByOutboxStatus(OutboxStatus.STARTED).getFirst().payload());

        final ContributionResponse cancelled = new ContributionResponse(contribution.sagaId(), id, contribution.contributionId(),
                ContributionStatus.CANCELLED, List.of());
        listener.onContributionCancelled(cancelled);
        listener.onContributionCancelled(cancelled);
        assertEquals(IntegrationStatus.CANCELLED, store.findById(id).orElseThrow().status());
        assertEquals(List.of("해석 불일치"), store.findById(id).orElseThrow().failures());
    }

    private CreationRequest request() {
        return new CreationRequest(UUID.randomUUID(), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                1, new ProductMarketId("BUY-A", "001"), TradeType.BUYING, new CatalogEntryId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), NOW, NOW.plusSeconds(60));
    }
    private static final class WorkflowRecorder implements IntegrationRepository, IntegrationOutboxDispatchRepository,
                       IntegrationContributionOutboxRepository, ObservationOutboxRepository {
        private Integration round;
        private Optional<UUID> flowId = Optional.empty();
        private Optional<ContributionSaga> contributionSaga = Optional.empty();
        private Optional<ApprovalSaga> approvalSaga = Optional.empty();
        private final List<IntegrationRequestOutboxMessage<?>> recorded = new ArrayList<>();
        private Optional<CreationResponse> response = Optional.empty();
        private Optional<CreationResponse> pendingResponse = Optional.empty();

        @Override
        public void saveCreationResponse(final CreationResponse created) {
            response = Optional.of(created);
            queueCreationResponse(created);
        }

        @Override
        public Optional<CreationResponse> findCreationResponse(final UUID flowId) {
            return response.filter(value -> value.flowId().equals(flowId));
        }

        @Override
        public void queueCreationResponse(final CreationResponse created) {
            pendingResponse = Optional.of(created);
        }

        @Override
        public List<CreationResponse> findCreationResponsesByOutboxStatus(final OutboxStatus status) {
            return pendingResponse.stream().toList();
        }

        @Override
        public void updateCreationResponseStatus(final UUID messageId, final OutboxStatus status) {
            pendingResponse = pendingResponse.filter(value -> !value.messageId().equals(messageId));
        }

        @Override
        public Optional<Integration> findById(final IntegrationId id) {
            return Optional.ofNullable(round).filter(value -> value.id().equals(id));
        }

        @Override
        public Optional<IntegrationId> findByFlowId(final UUID flowId) {
            return this.flowId.filter(flowId::equals).flatMap(id -> Optional.ofNullable(round).map(Integration::id));
        }

        @Override
        public Optional<ContributionSaga> findContributionSaga(final UUID sagaId) {
            return contributionSaga.filter(value -> value.sagaId().equals(sagaId));
        }

        @Override
        public Optional<ApprovalSaga> findApprovalSaga(final UUID sagaId) {
            return approvalSaga.filter(value -> value.sagaId().equals(sagaId));
        }

        @Override
        public void saveCreated(final Integration integration, final UUID id) {
            save(integration);
            flowId = Optional.of(id);
        }

        @Override
        public void save(final Integration integration) {
            round = integration;
        }

        @Override
        public void saveContributionSaga(final ContributionSaga saga) {
            contributionSaga = Optional.of(saga);
        }

        @Override
        public void saveApprovalSaga(final ApprovalSaga saga) {
            approvalSaga = Optional.of(saga);
        }

        @Override
        public void saveContributionRequest(final IntegrationRequestOutboxMessage<?> message) {
            recorded.add(message);
        }

        @Override
        public void saveObservationRequest(final IntegrationRequestOutboxMessage<?> message) {
            recorded.add(message);
        }

        @Override
        public List<IntegrationRequestOutboxMessage<?>> findByOutboxStatus(final OutboxStatus status) {
            return List.copyOf(recorded);
        }

        @Override
        public void updateRequestStatus(final UUID messageId, final OutboxStatus status) {
            recorded.removeIf(message -> message.messageId().equals(messageId));
        }
    }
}
