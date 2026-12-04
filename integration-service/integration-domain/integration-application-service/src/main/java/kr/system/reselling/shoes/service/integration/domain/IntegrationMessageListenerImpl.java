package kr.system.reselling.shoes.service.integration.domain;

import org.jspecify.annotations.NonNull;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import kr.system.reselling.shoes.service.integration.domain.event.IntegrationCreatedEvent;
import kr.system.reselling.shoes.service.integration.domain.mapper.IntegrationDataMapper;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation.ObservationOutboxHelper;
import kr.system.reselling.shoes.service.integration.domain.ports.input.message.listener.IntegrationMessageListener;
import kr.system.reselling.shoes.service.integration.domain.ports.output.message.publisher.IntegrationCreateResponseMessagePublisher;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class IntegrationMessageListenerImpl implements IntegrationMessageListener {

    private final IntegrationContributionSaga integrationContributionSaga;

    private final IntegrationApprovalSaga integrationApprovalSaga;

    private final IntegrationDataMapper integrationDataMapper;

    private final IntegrationCreateHelper integrationCreateHelper;

    private final IntegrationCreateResponseMessagePublisher responseMessagePublisher;

    private final ObservationOutboxHelper observationOutboxHelper;

    private final Validator validator;

    @Override
    @Transactional
    public void createIntegration(final IntegrationMessageListener.@NonNull CreationRequest creationRequest) {
        final Optional<ObservationOutboxMessage> completed = observationOutboxHelper
                .getCompletedObservationMessageByFlowIdAndOutboxStatus(creationRequest.flowId(), OutboxStatus.COMPLETED);

        if (completed.isPresent()) {
            responseMessagePublisher.publish(completed.get(), observationOutboxHelper::updateOutboxMessage);
            return;
        }

        final var violations = validator.validate(creationRequest);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }

        final IntegrationCreatedEvent createdEvent = integrationCreateHelper.createIntegration(creationRequest);

        observationOutboxHelper.saveObservationOutboxMessage(
                integrationDataMapper.toObservationEventPayload(createdEvent),
                createdEvent.getIntegration().getStatus(),
                OutboxStatus.STARTED,
                creationRequest.flowId()
        );
    }
    @Override
    public void onContributionCompleted(final @NonNull ContributionResponse response) {
        integrationContributionSaga.process(response);
    }

    @Override
    public void onContributionFailed(final @NonNull ContributionResponse response) {
        integrationContributionSaga.rollback(response);
    }

    @Override
    public void onContributionCancelled(final @NonNull ContributionResponse response) {
        integrationContributionSaga.rollback(response);
    }

    @Override
    public void onIntegrationApproved(final @NonNull ApprovalResponse response) {
        integrationApprovalSaga.process(response);
    }

    @Override
    public void onIntegrationCancelled(final @NonNull ApprovalResponse response) {
        integrationApprovalSaga.rollback(response);
    }

    @Override
    public void onIntegrationFailed(final @NonNull ApprovalResponse response) {
        integrationApprovalSaga.rollback(response);
    }
}
