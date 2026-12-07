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
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Approval;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Cancellation;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage.Contribution;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Release;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Type;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxScheduler;
import demo.integration.application.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import demo.integration.application.outbox.scheduler.observation.ObservationOutboxHelper;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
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
            new IntegrationApprovalSaga(store, contributionOutbox, observationOutbox, Runnable::run, domain, sagaHelper, new IntegrationDataMapper()),
            VALIDATION.getValidator(), observationOutbox, Runnable::run, mapper);

    @Test
    void rejectsNonPositivePriceBeforeCreatingRoundOrTransmission() {
        final CreationRequest request = request();
        final CreationRequest invalid = new CreationRequest(request.flowId(), request.productId(),
                request.observationId(), request.revision(), request.market(), request.tradeType(), request.entryId(),
                new Money(BigDecimal.ZERO), request.observedAt(), request.validUntil());
        assertThrows(ConstraintViolationException.class, () -> listener.createIntegration(invalid));
        assertTrue(store.findByFlowId(invalid.flowId()).isEmpty());
        assertTrue(store.findContributionRequestsByStatus(OutboxStatus.STARTED).isEmpty());
    }

    @Test
    void duplicateCreationAndResponsesProduceOneApprovalAndOneRelease() {
        final CreationRequest request = request();
        listener.createIntegration(request);
        listener.createIntegration(request);
        final IntegrationContributionOutboxMessage started = store.findContributionRequestsByStatus(OutboxStatus.STARTED).getFirst();
        assertEquals(1, store.findContributionRequestsByStatus(OutboxStatus.STARTED).size());
        final Contribution obligation = assertInstanceOf(Contribution.class, started.payload());
        assertEquals(Optional.empty(), obligation.sellingPrice());
        assertEquals(Optional.of(request.price()), obligation.buyingPrice());
        final IntegrationId id = store.findByFlowId(request.flowId()).orElseThrow();
        assertEquals(IntegrationStatus.PENDING, store.findById(id).orElseThrow().status());
        store.updateContributionRequestStatus(started.messageId(), OutboxStatus.COMPLETED);

        final ContributionResponse contribution = new ContributionResponse(started.saga().sagaId(), id, UUID.randomUUID(), ContributionStatus.COMPLETED, List.of());
        listener.onContributionCompleted(contribution);
        listener.onContributionCompleted(contribution);
        final ObservationOutboxMessage<?> approval = store.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED).getFirst();
        assertEquals(1, store.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED).size());
        assertInstanceOf(Approval.class, approval.payload());
        store.updateObservationMessageStatus(approval.messageId(), OutboxStatus.COMPLETED);

        final ApprovalResponse response = new ApprovalResponse(approval.saga().orElseThrow().sagaId(), id, IntegrationApprovalStatus.APPROVED, List.of());
        listener.onIntegrationApproved(response);
        listener.onIntegrationApproved(response);
        listener.onIntegrationFailed(new ApprovalResponse(approval.saga().orElseThrow().sagaId(), id, IntegrationApprovalStatus.FAILED, List.of()));
        assertEquals(1, store.findByTypeAndStatus(Type.PROFIT_RELEASE_FLOW_NAME, OutboxStatus.STARTED).size());
        assertInstanceOf(Release.class, store.findByTypeAndStatus(Type.PROFIT_RELEASE_FLOW_NAME, OutboxStatus.STARTED).getFirst().payload());
        assertEquals(IntegrationStatus.APPROVED, store.findById(id).orElseThrow().status());
    }

    @Test
    void anotherSagaStateKeepsAStartedContributionOutboxFromPublishing() {
        listener.createIntegration(request());
        final IntegrationContributionOutboxMessage message = store.findContributionRequestsByStatus(OutboxStatus.STARTED).getFirst();
        final ContributionSaga initial = store.findContributionSaga(message.saga().sagaId()).orElseThrow();
        final List<UUID> published = new ArrayList<>();
        final IntegrationContributionOutboxScheduler scheduler = new IntegrationContributionOutboxScheduler(contributionOutbox,
                (request, callback) -> {
                    published.add(request.messageId());
                    callback.accept(request, OutboxStatus.COMPLETED);
                });
        store.saveContributionSaga(new ContributionSaga(initial.sagaId(), initial.flowId(), initial.integrationId(),
                initial.contributionId(), SagaStatus.COMPENSATING, IntegrationStatus.CANCELLING));
        scheduler.processOutboxMessage();
        assertTrue(published.isEmpty());
        assertEquals(List.of(message.messageId()), store.findContributionRequestsByStatus(OutboxStatus.STARTED).stream()
                .map(IntegrationContributionOutboxMessage::messageId).toList());

        store.saveContributionSaga(initial);
        scheduler.processOutboxMessage();
        assertEquals(List.of(message.messageId()), published);
        assertTrue(store.findContributionRequestsByStatus(OutboxStatus.STARTED).isEmpty());
        assertEquals(initial, store.findContributionSaga(message.saga().sagaId()).orElseThrow());
    }

    @Test
    void failedApprovalWaitsForTheCorrelatedCompensationResponse() {
        final CreationRequest request = request();
        listener.createIntegration(request);
        final IntegrationContributionOutboxMessage started = store.findContributionRequestsByStatus(OutboxStatus.STARTED).getFirst();
        store.updateContributionRequestStatus(started.messageId(), OutboxStatus.COMPLETED);
        final IntegrationId id = store.findByFlowId(request.flowId()).orElseThrow();
        final ContributionResponse contribution = new ContributionResponse(started.saga().sagaId(), id, UUID.randomUUID(), ContributionStatus.COMPLETED, List.of());
        listener.onContributionCompleted(contribution);
        store.updateObservationMessageStatus(store.findByTypeAndStatus(Type.INTEGRATION_SAGA_NAME, OutboxStatus.STARTED).getFirst().messageId(), OutboxStatus.COMPLETED);

        final ApprovalResponse approval = new ApprovalResponse(started.saga().sagaId(), id, IntegrationApprovalStatus.FAILED, List.of("해석 불일치"));
        listener.onIntegrationFailed(approval);
        listener.onIntegrationFailed(approval);
        listener.onIntegrationApproved(new ApprovalResponse(started.saga().sagaId(), id, IntegrationApprovalStatus.APPROVED, List.of()));
        listener.onContributionCancelled(new ContributionResponse(started.saga().sagaId(), id, UUID.randomUUID(), ContributionStatus.CANCELLED, List.of()));
        assertEquals(IntegrationStatus.CANCELLING, store.findById(id).orElseThrow().status());
        assertEquals(1, store.findContributionRequestsByStatus(OutboxStatus.STARTED).size());
        assertInstanceOf(Cancellation.class, store.findContributionRequestsByStatus(OutboxStatus.STARTED).getFirst().payload());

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
    private static final class WorkflowRecorder implements IntegrationRepository,
            IntegrationContributionOutboxRepository, ObservationOutboxRepository {
        private Integration round;
        private Optional<UUID> flowId = Optional.empty();
        private Optional<ContributionSaga> contributionSaga = Optional.empty();
        private Optional<ApprovalSaga> approvalSaga = Optional.empty();
        private final List<IntegrationContributionOutboxMessage> contributions = new ArrayList<>();
        private final List<ObservationOutboxMessage<?>> observations = new ArrayList<>();
        private final List<UUID> dispatched = new ArrayList<>();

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
            contributions.replaceAll(message -> message.saga().sagaId().equals(saga.sagaId()) ? message.withSaga(saga) : message);
        }

        @Override
        public void saveApprovalSaga(final ApprovalSaga saga) {
            approvalSaga = Optional.of(saga);
        }

        @Override
        public void saveContributionRequest(final IntegrationContributionOutboxMessage message) {
            contributions.add(message);
            saveContributionSaga(message.saga());
        }

        @Override
        public List<IntegrationContributionOutboxMessage> findContributionRequestsByStatus(final OutboxStatus status) {
            return contributions.stream().filter(message -> !dispatched.contains(message.messageId())).toList();
        }

        @Override
        public void saveObservationMessage(final ObservationOutboxMessage<?> message) {
            if (message.type() == Type.INTEGRATION_SAGA_NAME) {
                message.saga().ifPresent(this::saveApprovalSaga);
            }
            if (observations.stream().noneMatch(existing -> existing.messageId().equals(message.messageId()))) {
                observations.add(message);
            }
            dispatched.remove(message.messageId());
        }

        @Override
        public Optional<ObservationOutboxMessage<?>> findByTypeAndFlowId(final Type type, final UUID flowId) {
            return observations.stream().filter(message -> message.type() == type && message.flowId().equals(flowId)).findFirst();
        }

        @Override
        public List<ObservationOutboxMessage<?>> findByTypeAndStatus(final Type type, final OutboxStatus status) {
            return observations.stream().filter(message -> message.type() == type && !dispatched.contains(message.messageId())).toList();
        }

        @Override
        public void updateContributionRequestStatus(final UUID messageId, final OutboxStatus status) {
            dispatched.add(messageId);
        }

        @Override
        public void updateObservationMessageStatus(final UUID messageId, final OutboxStatus status) {
            dispatched.add(messageId);
        }
    }
}
