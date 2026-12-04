package kr.system.reselling.shoes.service.integration.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ContributionStatus;
import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationApplicationException;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation.ObservationOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener.ContributionResponse;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.saga.SagaStep;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class IntegrationContributionSaga implements SagaStep<ContributionResponse> {

    private final IntegrationRepository integrationRepository;
    private final IntegrationContributionOutboxHelper contributionOutboxHelper;
    private final ObservationOutboxHelper acceptanceOutboxHelper;
    private final IntegrationDataMapper integrationDataMapper;
    private final IntegrationDomainService integrationDomainService;
    private final IntegrationSagaHelper integrationSagaHelper;
    private final Clock clock;

    @Override
    @Transactional
    public void process(final @NonNull ContributionResponse response) {
        final Optional<IntegrationContributionOutboxMessage> current = contributionOutboxHelper
                .getBySagaIdAndSagaStatus(response.sagaId(), SagaStatus.STARTED);
        if (current.isEmpty()) return;

        final Integration integration = integrationSagaHelper.findIntegration(response.integrationId());
        integration.contribute();
        integrationRepository.save(integration);

        final IntegrationStatus integrationStatus = integration.getStatus();
        final SagaStatus sagaStatus = integrationSagaHelper.integrationStatusToSagaStatus(integrationStatus);
        updateContributionOutboxMessage(current.get(), integrationStatus, sagaStatus);
        acceptanceOutboxHelper.saveApprovalOutboxMessage(
                integrationDataMapper.toApprovalEventPayload(integration, clock.instant()),
                integrationStatus,
                sagaStatus,
                OutboxStatus.STARTED,
                response.sagaId());
    }

    @Override
    @Transactional
    public void rollback(final @NonNull ContributionResponse response) {
        if (response.contributionStatus() == ContributionStatus.COMPLETED) return;
        final SagaStatus expectedSagaStatus = response.contributionStatus() == ContributionStatus.FAILED
                ? SagaStatus.STARTED
                : SagaStatus.COMPENSATING;

        final Optional<IntegrationContributionOutboxMessage> current = contributionOutboxHelper
                .getBySagaIdAndSagaStatus(response.sagaId(), expectedSagaStatus);
        if (current.isEmpty()) return;

        final Integration integration = integrationSagaHelper.findIntegration(response.integrationId());
        final Optional<ObservationOutboxMessage> approvalOutbox =
                response.contributionStatus() == ContributionStatus.CANCELLED
                        ? Optional.of(acceptanceOutboxHelper
                                .getApprovalMessageBySagaIdAndSagaStatus(response.sagaId(), SagaStatus.COMPENSATING)
                                .orElseThrow(() -> new IntegrationApplicationException(
                                        "Observation Approval 보상 Outbox를 찾을 수 없습니다. sagaId=" + response.sagaId())))
                        : Optional.empty();
        integration.cancel(response.failureMessages());
        integrationRepository.save(integration);

        final IntegrationStatus integrationStatus = integration.getStatus();
        final SagaStatus sagaStatus = integrationSagaHelper.integrationStatusToSagaStatus(integrationStatus);
        updateContributionOutboxMessage(current.get(), integrationStatus, sagaStatus);
        approvalOutbox.ifPresent(outbox -> updateAcceptanceOutboxMessage(outbox, integrationStatus, sagaStatus));
    }

    private void updateContributionOutboxMessage(final @NonNull IntegrationContributionOutboxMessage outbox,
                                                 final @NonNull IntegrationStatus integrationStatus,
                                                 final @NonNull SagaStatus sagaStatus) {
        outbox.setProcessedAt(clock.instant());
        outbox.setIntegrationStatus(integrationStatus);
        outbox.setSagaStatus(sagaStatus);
        contributionOutboxHelper.save(outbox);
    }

    private void updateAcceptanceOutboxMessage(final @NonNull ObservationOutboxMessage outboxMessage,
                                                final @NonNull IntegrationStatus integrationStatus,
                                                final @NonNull SagaStatus sagaStatus) {
        outboxMessage.setProcessedAt(clock.instant());
        outboxMessage.setIntegrationStatus(integrationStatus);
        outboxMessage.setSagaStatus(sagaStatus);
        acceptanceOutboxHelper.save(outboxMessage);
    }
}
