package kr.system.reselling.shoes.service.integration.domain;

import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationApplicationException;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.IntegrationApprovalEventPayload;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation.ObservationOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener.ContributionResponse;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class IntegrationContributionSagaTest {

    private static final Instant NOW = Instant.parse("2026-10-12T00:00:00Z");

    private final IntegrationRepository integrationRepository = mock(IntegrationRepository.class);
    private final IntegrationContributionOutboxHelper contributionOutboxHelper =
            mock(IntegrationContributionOutboxHelper.class);
    private final ObservationOutboxHelper acceptanceOutboxHelper = mock(ObservationOutboxHelper.class);
    private final IntegrationDataMapper integrationDataMapper = mock(IntegrationDataMapper.class);
    private final IntegrationDomainService integrationDomainService = mock(IntegrationDomainService.class);
    private final IntegrationSagaHelper integrationSagaHelper = mock(IntegrationSagaHelper.class);
    private final IntegrationContributionSaga saga = new IntegrationContributionSaga(
            integrationRepository,
            contributionOutboxHelper,
            acceptanceOutboxHelper,
            integrationDataMapper,
            integrationDomainService,
            integrationSagaHelper,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void completedResponseWithoutStartedOutboxIsIgnored() {
        final ContributionResponse response = response(ContributionStatus.COMPLETED);
        when(contributionOutboxHelper.getBySagaIdAndSagaStatus(
                response.sagaId(), SagaStatus.STARTED)).thenReturn(Optional.empty());

        assertThatCode(() -> saga.process(response)).doesNotThrowAnyException();

        verifyNoInteractions(
                integrationRepository,
                acceptanceOutboxHelper,
                integrationDataMapper,
                integrationDomainService,
                integrationSagaHelper);
    }

    @Test
    void completedContributionMovesIntegrationForwardAndCreatesApprovalRequest() {
        final ContributionResponse response = response(ContributionStatus.COMPLETED);
        final IntegrationContributionOutboxMessage contributionOutbox =
                mock(IntegrationContributionOutboxMessage.class);
        final Integration integration = mock(Integration.class);
        final IntegrationApprovalEventPayload payload = mock(IntegrationApprovalEventPayload.class);
        when(contributionOutboxHelper.getBySagaIdAndSagaStatus(response.sagaId(), SagaStatus.STARTED))
                .thenReturn(Optional.of(contributionOutbox));
        when(integrationSagaHelper.findIntegration(response.integrationId())).thenReturn(integration);
        when(integration.getStatus()).thenReturn(IntegrationStatus.CONTRIBUTED);
        when(integrationSagaHelper.integrationStatusToSagaStatus(IntegrationStatus.CONTRIBUTED))
                .thenReturn(SagaStatus.PROCESSING);
        when(integrationDataMapper.toApprovalEventPayload(integration, NOW)).thenReturn(payload);

        saga.process(response);

        verify(integration).contribute();
        verify(integrationRepository).save(integration);
        verify(contributionOutbox).setIntegrationStatus(IntegrationStatus.CONTRIBUTED);
        verify(contributionOutbox).setSagaStatus(SagaStatus.PROCESSING);
        verify(contributionOutboxHelper).save(contributionOutbox);
        verify(acceptanceOutboxHelper).saveApprovalOutboxMessage(
                payload,
                IntegrationStatus.CONTRIBUTED,
                SagaStatus.PROCESSING,
                OutboxStatus.STARTED,
                response.sagaId());
    }

    @Test
    void failedContributionCancelsIntegrationWithoutCreatingApprovalRequest() {
        final ContributionResponse response = response(ContributionStatus.FAILED);
        final IntegrationContributionSaga actualDomainSaga = new IntegrationContributionSaga(
                integrationRepository, contributionOutboxHelper, acceptanceOutboxHelper,
                integrationDataMapper, new IntegrationDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC)),
                integrationSagaHelper, Clock.fixed(NOW, ZoneOffset.UTC));
        final IntegrationContributionOutboxMessage contributionOutbox =
                mock(IntegrationContributionOutboxMessage.class);
        final Integration integration = Integration.builder()
                .marketId(new ProductMarketId("KREAM", "P-1"))
                .observationId(new ObservationId(UUID.randomUUID()))
                .observedAt(NOW)
                .trackingId(new TrackingId(UUID.randomUUID()))
                .tradeType(TradeType.BUYING)
                .validUntil(NOW.plusSeconds(3600))
                .status(IntegrationStatus.PENDING)
                .failureMessages(new ArrayList<>())
                .build();
        when(contributionOutboxHelper.getBySagaIdAndSagaStatus(response.sagaId(), SagaStatus.STARTED))
                .thenReturn(Optional.of(contributionOutbox));
        when(integrationSagaHelper.findIntegration(response.integrationId())).thenReturn(integration);
        when(integrationSagaHelper.integrationStatusToSagaStatus(IntegrationStatus.CANCELLED))
                .thenReturn(SagaStatus.COMPENSATED);

        actualDomainSaga.rollback(response);

        assertThat(integration.getStatus()).isEqualTo(IntegrationStatus.CANCELLED);
        assertThat(integration.getFailureMessages()).containsExactlyElementsOf(response.failureMessages());
        verify(integrationRepository).save(integration);
        verify(contributionOutbox).setIntegrationStatus(IntegrationStatus.CANCELLED);
        verify(contributionOutbox).setSagaStatus(SagaStatus.COMPENSATED);
        verify(acceptanceOutboxHelper, never()).saveApprovalOutboxMessage(
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any());
    }

    @Test
    void cancelledContributionCompletesSagaAfterCompensation() {
        final ContributionResponse response = response(ContributionStatus.CANCELLED);
        final IntegrationContributionOutboxMessage contributionOutbox =
                mock(IntegrationContributionOutboxMessage.class);
        final ObservationOutboxMessage approvalOutbox = mock(ObservationOutboxMessage.class);
        final Integration integration = mock(Integration.class);
        when(contributionOutboxHelper.getBySagaIdAndSagaStatus(response.sagaId(), SagaStatus.COMPENSATING))
                .thenReturn(Optional.of(contributionOutbox));
        when(integrationSagaHelper.findIntegration(response.integrationId())).thenReturn(integration);
        when(integration.getStatus()).thenReturn(IntegrationStatus.CANCELLED);
        when(integrationSagaHelper.integrationStatusToSagaStatus(IntegrationStatus.CANCELLED))
                .thenReturn(SagaStatus.COMPENSATED);
        when(acceptanceOutboxHelper.getApprovalMessageBySagaIdAndSagaStatus(
                response.sagaId(), SagaStatus.COMPENSATING)).thenReturn(Optional.of(approvalOutbox));

        saga.rollback(response);

        verify(contributionOutbox).setSagaStatus(SagaStatus.COMPENSATED);
        verify(acceptanceOutboxHelper).save(approvalOutbox);
        verify(approvalOutbox).setIntegrationStatus(IntegrationStatus.CANCELLED);
        verify(approvalOutbox).setSagaStatus(SagaStatus.COMPENSATED);
    }

    @Test
    void missingCompensationOutboxFailsBeforeChangingIntegrationOrContribution() {
        final ContributionResponse response = response(ContributionStatus.CANCELLED);
        final IntegrationContributionOutboxMessage contributionOutbox = mock(IntegrationContributionOutboxMessage.class);
        final Integration integration = mock(Integration.class);
        when(contributionOutboxHelper.getBySagaIdAndSagaStatus(response.sagaId(), SagaStatus.COMPENSATING))
                .thenReturn(Optional.of(contributionOutbox));
        when(integrationSagaHelper.findIntegration(response.integrationId())).thenReturn(integration);
        when(acceptanceOutboxHelper.getApprovalMessageBySagaIdAndSagaStatus(response.sagaId(), SagaStatus.COMPENSATING))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> saga.rollback(response))
                .isInstanceOf(IntegrationApplicationException.class);

        verifyNoInteractions(integrationDomainService, integrationRepository, contributionOutbox);
        verify(contributionOutboxHelper, never()).save(contributionOutbox);
    }

    private static ContributionResponse response(final ContributionStatus status) {
        return ContributionResponse.builder()
                .sagaId(UUID.randomUUID())
                .integrationId(UUID.randomUUID())
                .contributionId(UUID.randomUUID())
                .contributionStatus(status)
                .failureMessages(List.of("failure"))
                .createdAt(NOW)
                .build();
    }
}
