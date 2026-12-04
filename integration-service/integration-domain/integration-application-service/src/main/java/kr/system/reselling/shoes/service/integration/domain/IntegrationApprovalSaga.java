package kr.system.reselling.shoes.service.integration.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationApprovedEvent;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCancelledEvent;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationDomainException;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation.ObservationOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.contribution.IntegrationContributionOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener.ApprovalResponse;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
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
public class IntegrationApprovalSaga implements SagaStep<ApprovalResponse> {

    private final IntegrationRepository integrationRepository;

    private final ObservationOutboxHelper acceptanceOutboxHelper;

    private final IntegrationContributionOutboxHelper contributionOutboxHelper;

    private final IntegrationDomainService integrationDomainService;

    private final IntegrationDataMapper integrationDataMapper;

    private final IntegrationSagaHelper integrationSagaHelper;

    private final Clock clock;

    @Override
    @Transactional
    public void process(final @NonNull ApprovalResponse response) {
        final Optional<ObservationOutboxMessage> current = acceptanceOutboxHelper.getApprovalMessageBySagaIdAndSagaStatus(
                response.sagaId(), SagaStatus.PROCESSING);
        if (current.isEmpty()) return;

        final ObservationOutboxMessage outboxMessage = current.get();
        final IntegrationApprovedEvent approvedEvent = approveIntegration(response);

        final IntegrationStatus integrationStatus = approvedEvent.getIntegration().getStatus();
        final SagaStatus sagaStatus = integrationSagaHelper.integrationStatusToSagaStatus(integrationStatus);

        updateApprovalOutboxMessage(outboxMessage, integrationStatus, sagaStatus);
        acceptanceOutboxHelper.saveProfitReleaseMessage(
                response.sagaId(), response.integrationId(), clock.instant());
    }

    @Override
    @Transactional
    public void rollback(final @NonNull ApprovalResponse response) {
        final Optional<ObservationOutboxMessage> current = acceptanceOutboxHelper.getApprovalMessageBySagaIdAndSagaStatus(
                response.sagaId(), integrationSagaHelper.getAcceptanceResponseTarget(response.acceptanceStatus()));
        if (current.isEmpty()) return;

        final ObservationOutboxMessage outboxMessage = current.get();

        if (response.acceptanceStatus() == IntegrationApprovalStatus.FAILED) {
            final IntegrationCancelledEvent event = startIntegrationCancellation(response);
            final IntegrationStatus integrationStatus = event.getIntegration().getStatus();
            final SagaStatus sagaStatus = integrationSagaHelper.integrationStatusToSagaStatus(integrationStatus);
            updateApprovalOutboxMessage(outboxMessage, integrationStatus, sagaStatus);
            contributionOutboxHelper.saveContributionOutboxMessage(
                    integrationDataMapper.toContributionEventPayload(event),
                    integrationStatus,
                    sagaStatus,
                    OutboxStatus.STARTED,
                    response.sagaId());
            return;
        }

        final Integration integration = integrationSagaHelper.findIntegration(response.integrationId());
        final Optional<IntegrationContributionOutboxMessage> contributionOutbox =
                response.acceptanceStatus() == IntegrationApprovalStatus.CANCELLED
                        ? Optional.of(contributionOutboxHelper
                                .getBySagaIdAndSagaStatus(response.sagaId(), SagaStatus.COMPENSATING)
                                .orElseThrow(() -> new IntegrationDomainException(
                                        "Contribution outbox를 찾을 수 없습니다. sagaId=" + response.sagaId())))
                        : Optional.empty();
        integration.cancel(response.failureMessages());
        integrationRepository.save(integration);

        final IntegrationStatus integrationStatus = integration.getStatus();
        final SagaStatus sagaStatus = integrationSagaHelper.integrationStatusToSagaStatus(integration.getStatus());

        updateApprovalOutboxMessage(outboxMessage, integrationStatus, sagaStatus);

        contributionOutbox.ifPresent(outbox -> updateContributionOutboxMessage(outbox, integrationStatus, sagaStatus));
    }

    private @NonNull IntegrationApprovedEvent approveIntegration(@NonNull ApprovalResponse response) {
        final Integration integration = integrationSagaHelper.findIntegration(response.integrationId());
        final IntegrationApprovedEvent approvedEvent =
                integrationDomainService.approveIntegration(integration);

        integrationRepository.save(integration);
        return approvedEvent;
    }

    private @NonNull IntegrationCancelledEvent startIntegrationCancellation(@NonNull ApprovalResponse response) {
        final Integration integration = integrationSagaHelper.findIntegration(response.integrationId());
        final IntegrationCancelledEvent event = integrationDomainService
                .startIntegrationCancellation(integration, response.failureMessages());
        integrationRepository.save(integration);
        return event;
    }


    private void updateApprovalOutboxMessage(final @NonNull ObservationOutboxMessage outbox,
                                             final @NonNull IntegrationStatus integrationStatus,
                                             final @NonNull SagaStatus sagaStatus) {
        outbox.setIntegrationStatus(integrationStatus);
        outbox.setSagaStatus(sagaStatus);
        outbox.setProcessedAt(clock.instant());
        acceptanceOutboxHelper.save(outbox);
    }

    private void updateContributionOutboxMessage(
            final @NonNull IntegrationContributionOutboxMessage outboxMessage,
            final @NonNull IntegrationStatus integrationStatus,
            final @NonNull SagaStatus sagaStatus
    ) {
        outboxMessage.setIntegrationStatus(integrationStatus);
        outboxMessage.setSagaStatus(sagaStatus);
        outboxMessage.setProcessedAt(clock.instant());
        contributionOutboxHelper.save(outboxMessage);
    }
}
