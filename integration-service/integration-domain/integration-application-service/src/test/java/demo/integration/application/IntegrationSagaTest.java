package demo.integration.application;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.integration.application.ports.input.IntegrationMessageListener.ApprovalResponse;
import demo.integration.application.ports.input.IntegrationMessageListener.ContributionResponse;
import demo.integration.application.ports.input.IntegrationMessageListener.CreationRequest;
import demo.integration.application.ports.output.IntegrationContributionOutbox;
import demo.integration.application.ports.output.IntegrationCreationOutbox;
import demo.integration.application.ports.output.IntegrationObservationOutbox;
import demo.integration.application.ports.output.IntegrationRepository;
import demo.integration.application.ports.output.IntegrationRequestOutbox;
import demo.integration.application.ports.output.IntegrationRequestOutbox.Approval;
import demo.integration.application.ports.output.IntegrationRequestOutbox.Cancellation;
import demo.integration.application.ports.output.IntegrationRequestOutbox.Contribution;
import demo.integration.application.ports.output.IntegrationRequestOutbox.Release;
import demo.integration.application.ports.output.IntegrationRequestOutbox.Transmission;
import demo.integration.domain.IntegrationDomainServiceImpl;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.valueobject.IntegrationStatus;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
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
    private final IntegrationDomainServiceImpl domain = new IntegrationDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC));
    private final IntegrationDataMapper mapper = new IntegrationDataMapper();
    private final IntegrationMessageListenerImpl listener = new IntegrationMessageListenerImpl(store,
            new IntegrationCreateHelper(store, store, domain, mapper),
            new IntegrationContributionSaga(store, store, store, Runnable::run, mapper),
            new IntegrationApprovalSaga(store, store, store, Runnable::run, domain, mapper),
            VALIDATION.getValidator(), store, Runnable::run, mapper);

    @Test
    void rejectsNonPositivePriceBeforeCreatingRoundOrTransmission() {
        final CreationRequest request = request();
        final CreationRequest invalid = new CreationRequest(request.flowId(), request.productId(),
                request.observationId(), request.revision(), request.market(), request.tradeType(), request.entryId(),
                new Money(BigDecimal.ZERO), request.observedAt(), request.validUntil());
        assertThrows(ConstraintViolationException.class, () -> listener.createIntegration(invalid));
        assertTrue(store.findByFlowId(invalid.flowId()).isEmpty());
        assertTrue(store.pending().isEmpty());
    }

    @Test
    void duplicateCreationAndResponsesProduceOneApprovalAndOneRelease() {
        final CreationRequest request = request();
        listener.createIntegration(request);
        listener.createIntegration(request);
        final Transmission started = store.pending().getFirst();
        assertEquals(1, store.pending().size());
        final Contribution obligation = assertInstanceOf(Contribution.class, started.payload());
        assertEquals(Optional.empty(), obligation.sellingPrice());
        assertEquals(Optional.of(request.price()), obligation.buyingPrice());
        final IntegrationId id = store.findByFlowId(request.flowId()).orElseThrow();
        assertEquals(IntegrationStatus.PENDING, store.findById(id).orElseThrow().status());
        store.markPublished(started.messageId());

        final ContributionResponse contribution = new ContributionResponse(started.sagaId(), id, UUID.randomUUID(), List.of());
        listener.onContributionCompleted(contribution);
        listener.onContributionCompleted(contribution);
        final Transmission approval = store.pending().getFirst();
        assertEquals(1, store.pending().size());
        assertInstanceOf(Approval.class, approval.payload());
        store.markPublished(approval.messageId());

        final ApprovalResponse response = new ApprovalResponse(approval.sagaId(), id, List.of());
        listener.onIntegrationApproved(response);
        listener.onIntegrationApproved(response);
        listener.onIntegrationFailed(response);
        assertEquals(1, store.pending().size());
        assertInstanceOf(Release.class, store.pending().getFirst().payload());
        assertEquals(IntegrationStatus.APPROVED, store.findById(id).orElseThrow().status());
    }

    @Test
    void failedApprovalWaitsForTheCorrelatedCompensationResponse() {
        final CreationRequest request = request();
        listener.createIntegration(request);
        final Transmission started = store.pending().getFirst();
        store.markPublished(started.messageId());
        final IntegrationId id = store.findByFlowId(request.flowId()).orElseThrow();
        final ContributionResponse contribution = new ContributionResponse(started.sagaId(), id, UUID.randomUUID(), List.of());
        listener.onContributionCompleted(contribution);
        store.markPublished(store.pending().getFirst().messageId());

        final ApprovalResponse approval = new ApprovalResponse(started.sagaId(), id, List.of("해석 불일치"));
        listener.onIntegrationFailed(approval);
        listener.onIntegrationFailed(approval);
        listener.onIntegrationApproved(approval);
        listener.onContributionCancelled(new ContributionResponse(started.sagaId(), id, UUID.randomUUID(), List.of()));
        assertEquals(IntegrationStatus.CANCELLING, store.findById(id).orElseThrow().status());
        assertEquals(1, store.pending().size());
        assertInstanceOf(Cancellation.class, store.pending().getFirst().payload());

        listener.onContributionCancelled(contribution);
        listener.onContributionCancelled(contribution);
        assertEquals(IntegrationStatus.CANCELLED, store.findById(id).orElseThrow().status());
        assertEquals(List.of("해석 불일치"), store.findById(id).orElseThrow().failures());
    }

    private CreationRequest request() {
        return new CreationRequest(UUID.randomUUID(), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                1, new ProductMarketId("BUY-A", "001"), TradeType.BUYING, new CatalogEntryId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), NOW, NOW.plusSeconds(60));
    }
    private static final class WorkflowRecorder implements IntegrationRepository, IntegrationRequestOutbox, IntegrationCreationOutbox,
                       IntegrationContributionOutbox, IntegrationObservationOutbox {
        private Integration round;
        private Optional<UUID> flowId = Optional.empty();
        private Optional<ContributionSaga> contributionSaga = Optional.empty();
        private Optional<ApprovalSaga> approvalSaga = Optional.empty();
        private final List<Transmission> recorded = new ArrayList<>();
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
        public List<CreationResponse> pendingCreationResponses() {
            return pendingResponse.stream().toList();
        }

        @Override
        public void markCreationResponsePublished(final UUID messageId) {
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
        public void saveContributionRequest(final Transmission message) {
            recorded.add(message);
        }

        @Override
        public void saveObservationRequest(final Transmission message) {
            recorded.add(message);
        }

        @Override
        public List<Transmission> pending() {
            return List.copyOf(recorded);
        }

        @Override
        public void markPublished(final UUID messageId) {
            recorded.removeIf(message -> message.messageId().equals(messageId));
        }
    }
}
