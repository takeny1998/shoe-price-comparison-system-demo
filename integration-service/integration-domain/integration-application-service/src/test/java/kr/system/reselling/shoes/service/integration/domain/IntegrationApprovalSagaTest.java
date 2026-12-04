package kr.system.reselling.shoes.service.integration.domain;

import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationDomainException;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation.ObservationOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener.ApprovalResponse;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.saga.integration.SagaConstants;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class IntegrationApprovalSagaTest {

    @Test
    void missingContributionOutboxFailsBeforeChangingIntegrationOrApproval() {
        final UUID sagaId = UUID.randomUUID();
        final UUID integrationId = UUID.randomUUID();
        final IntegrationRepository repository = mock(IntegrationRepository.class);
        final ObservationOutboxHelper approvalHelper = mock(ObservationOutboxHelper.class);
        final IntegrationContributionOutboxHelper contributionHelper = mock(IntegrationContributionOutboxHelper.class);
        final IntegrationDomainService domainService = mock(IntegrationDomainService.class);
        final IntegrationSagaHelper sagaHelper = mock(IntegrationSagaHelper.class);
        final Integration integration = mock(Integration.class);
        final ObservationOutboxMessage approval = mock(ObservationOutboxMessage.class);
        final IntegrationApprovalSaga saga = new IntegrationApprovalSaga(
                repository, approvalHelper, contributionHelper, domainService,
                mock(IntegrationDataMapper.class), sagaHelper, Clock.systemUTC());
        when(sagaHelper.getAcceptanceResponseTarget(IntegrationApprovalStatus.CANCELLED))
                .thenReturn(new SagaStatus[]{SagaStatus.PROCESSING});
        when(approvalHelper.getApprovalMessageBySagaIdAndSagaStatus(sagaId, SagaStatus.PROCESSING))
                .thenReturn(Optional.of(approval));
        when(sagaHelper.findIntegration(integrationId)).thenReturn(integration);
        when(contributionHelper.getBySagaIdAndSagaStatus(sagaId, SagaStatus.COMPENSATING))
                .thenReturn(Optional.empty());

        final ApprovalResponse response = ApprovalResponse.builder()
                .sagaId(sagaId).integrationId(integrationId)
                .observationId(UUID.randomUUID())
                .failureMessages(List.of())
                .createdAt(Instant.parse("2026-08-27T01:00:00Z"))
                .acceptanceStatus(IntegrationApprovalStatus.CANCELLED).build();
        assertThatThrownBy(() -> saga.rollback(response)).isInstanceOf(IntegrationDomainException.class);
        verifyNoInteractions(domainService, repository, approval);
        verify(approvalHelper, never()).save(any());
    }

    @Test
    void productApprovalCreatesProfitReleaseRequestWithoutCreatingAnotherContribution() {
        final UUID sagaId = UUID.randomUUID();
        final UUID integrationId = UUID.randomUUID();
        final Instant observedAt = Instant.parse("2026-08-27T01:00:00Z");
        final Instant processedAt = observedAt.plusSeconds(150);
        final Clock clock = Clock.fixed(processedAt, ZoneOffset.UTC);
        final ObservationId observationId = new ObservationId(UUID.randomUUID());
        final ProductMarketId marketId = new ProductMarketId("KREAM", "P-1");
        final Integration integration = Integration.builder()
                .trackingId(new TrackingId(UUID.randomUUID()))
                .id(new IntegrationId(integrationId))
                .observationId(observationId)
                .revision(2L)
                .marketId(marketId)
                .tradeType(TradeType.BUYING)
                .observedAt(observedAt)
                .validUntil(observedAt.plusSeconds(3600))
                .status(IntegrationStatus.CONTRIBUTED)
                .createdAt(observedAt.plusSeconds(30))
                .lines(List.of())
                .failureMessages(List.of())
                .build();
        final InMemoryIntegrationRepository repository = new InMemoryIntegrationRepository(integration);
        final ObservationOutboxMessage approvalOutbox = ObservationOutboxMessage.builder()
                .createdAt(processedAt)
                .payload("{}")
                .type(SagaConstants.INTEGRATION_SAGA_NAME)
                .id(UUID.randomUUID())
                .sagaId(sagaId)
                .integrationStatus(IntegrationStatus.CONTRIBUTED)
                .sagaStatus(SagaStatus.PROCESSING)
                .outboxStatus(OutboxStatus.STARTED)
                .build();
        final StubObservationOutboxHelper approvalOutboxHelper =
                new StubObservationOutboxHelper(clock, approvalOutbox);
        final CapturingContributionOutboxHelper contributionOutboxHelper =
                new CapturingContributionOutboxHelper();
        final IntegrationApprovalSaga saga = new IntegrationApprovalSaga(
                repository,
                approvalOutboxHelper,
                contributionOutboxHelper,
                new IntegrationDomainServiceImpl(clock),
                new IntegrationDataMapper(),
                new IntegrationSagaHelper(repository),
                clock
        );

        saga.process(ApprovalResponse.builder()
                .sagaId(sagaId)
                .integrationId(integrationId)
                .observationId(observationId.getValue())
                .failureMessages(List.of())
                .createdAt(processedAt)
                .acceptanceStatus(IntegrationApprovalStatus.APPROVED)
                .build());

        assertThat(integration.getStatus()).isEqualTo(IntegrationStatus.APPROVED);
        assertThat(contributionOutboxHelper.payload).isNull();
        assertThat(approvalOutboxHelper.releaseSagaId).isEqualTo(sagaId);
        assertThat(approvalOutboxHelper.releaseIntegrationId).isEqualTo(integrationId);
        assertThat(approvalOutboxHelper.releaseCreatedAt).isEqualTo(processedAt);
        assertThat(approvalOutbox.getProcessedAt()).isEqualTo(processedAt);
        assertThat(approvalOutbox.getIntegrationStatus()).isEqualTo(IntegrationStatus.APPROVED);
        assertThat(approvalOutbox.getSagaStatus()).isEqualTo(SagaStatus.SUCCEEDED);
    }

    @Test
    void failedProductApprovalStartsContributionCancellation() {
        final UUID sagaId = UUID.randomUUID();
        final UUID integrationId = UUID.randomUUID();
        final Instant observedAt = Instant.parse("2026-08-27T01:00:00Z");
        final Instant processedAt = observedAt.plusSeconds(150);
        final Clock clock = Clock.fixed(processedAt, ZoneOffset.UTC);
        final ObservationId observationId = new ObservationId(UUID.randomUUID());
        final Integration integration = Integration.builder()
                .trackingId(new TrackingId(UUID.randomUUID()))
                .id(new IntegrationId(integrationId))
                .observationId(observationId)
                .revision(2L)
                .marketId(new ProductMarketId("KREAM", "P-1"))
                .tradeType(TradeType.BUYING)
                .observedAt(observedAt)
                .validUntil(observedAt.plusSeconds(3600))
                .status(IntegrationStatus.CONTRIBUTED)
                .createdAt(observedAt.plusSeconds(30))
                .lines(List.of())
                .failureMessages(List.of())
                .build();
        final InMemoryIntegrationRepository repository = new InMemoryIntegrationRepository(integration);
        final ObservationOutboxMessage approvalOutbox = ObservationOutboxMessage.builder()
                .createdAt(processedAt)
                .payload("{}")
                .type(SagaConstants.INTEGRATION_SAGA_NAME)
                .id(UUID.randomUUID())
                .sagaId(sagaId)
                .integrationStatus(IntegrationStatus.CONTRIBUTED)
                .sagaStatus(SagaStatus.PROCESSING)
                .outboxStatus(OutboxStatus.STARTED)
                .build();
        final StubObservationOutboxHelper approvalOutboxHelper =
                new StubObservationOutboxHelper(clock, approvalOutbox);
        final CapturingContributionOutboxHelper contributionOutboxHelper =
                new CapturingContributionOutboxHelper();
        final IntegrationApprovalSaga saga = new IntegrationApprovalSaga(
                repository,
                approvalOutboxHelper,
                contributionOutboxHelper,
                new IntegrationDomainServiceImpl(clock),
                new IntegrationDataMapper(),
                new IntegrationSagaHelper(repository),
                clock);

        saga.rollback(ApprovalResponse.builder()
                .sagaId(sagaId)
                .observationId(observationId.getValue())
                .integrationId(integrationId)
                .acceptanceStatus(IntegrationApprovalStatus.FAILED)
                .failureMessages(List.of("revision mismatch"))
                .createdAt(processedAt)
                .build());

        assertThat(integration.getStatus()).isEqualTo(IntegrationStatus.CANCELLING);
        assertThat(approvalOutbox.getIntegrationStatus()).isEqualTo(IntegrationStatus.CANCELLING);
        assertThat(approvalOutbox.getSagaStatus()).isEqualTo(SagaStatus.COMPENSATING);
        assertThat(contributionOutboxHelper.payload).isNotNull();
        assertThat(contributionOutboxHelper.integrationStatus).isEqualTo(IntegrationStatus.CANCELLING);
        assertThat(contributionOutboxHelper.sagaStatus).isEqualTo(SagaStatus.COMPENSATING);
    }

    private static final class InMemoryIntegrationRepository implements IntegrationRepository {
        private Integration integration;

        private InMemoryIntegrationRepository(final Integration integration) {
            this.integration = integration;
        }

        @Override
        public Integration save(final Integration integration) {
            this.integration = integration;
            return integration;
        }

        @Override
        public Optional<Integration> findById(final IntegrationId integrationId) {
            if (integration == null || !integration.getId().equals(integrationId)) {
                return Optional.empty();
            }
            return Optional.of(integration);
        }

        @Override
        public Optional<Integration> findByTrackingId(final TrackingId trackingId) {
            if (integration == null || !trackingId.equals(integration.getTrackingId())) {
                return Optional.empty();
            }
            return Optional.of(integration);
        }

        @Override
        public boolean existsByObservationId(final ObservationId observationId) {
            return integration != null && integration.getObservationId().equals(observationId);
        }
    }

    private static final class StubObservationOutboxHelper extends ObservationOutboxHelper {
        private final ObservationOutboxMessage approvalOutbox;
        private UUID releaseSagaId;
        private UUID releaseIntegrationId;
        private Instant releaseCreatedAt;

        private StubObservationOutboxHelper(final Clock clock, final ObservationOutboxMessage approvalOutbox) {
            super(null, null, clock);
            this.approvalOutbox = approvalOutbox;
        }

        @Override
        public Optional<ObservationOutboxMessage> getApprovalMessageBySagaIdAndSagaStatus(
                final UUID sagaId,
                final SagaStatus... statuses
        ) {
            return Optional.of(approvalOutbox);
        }

        @Override
        public ObservationOutboxMessage save(final ObservationOutboxMessage message) {
            return message;
        }

        @Override
        public void saveProfitReleaseMessage(
                final UUID sagaId,
                final UUID integrationId,
                final Instant createdAt) {
            releaseSagaId = sagaId;
            releaseIntegrationId = integrationId;
            releaseCreatedAt = createdAt;
        }
    }

    private static final class CapturingContributionOutboxHelper extends IntegrationContributionOutboxHelper {
        private kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionEventPayload payload;
        private IntegrationStatus integrationStatus;
        private SagaStatus sagaStatus;

        private CapturingContributionOutboxHelper() {
            super(null, null);
        }

        @Override
        public void saveContributionOutboxMessage(
                final kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionEventPayload payload,
                final IntegrationStatus integrationStatus,
                final SagaStatus sagaStatus,
                final OutboxStatus outboxStatus,
                final UUID sagaId
        ) {
            this.payload = payload;
            this.integrationStatus = integrationStatus;
            this.sagaStatus = sagaStatus;
        }
    }
}
