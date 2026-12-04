package kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.ports.output.message.publisher.IntegrationCreateResponseMessagePublisher;
import kr.system.reselling.shoes.service.integration.domain.ports.output.message.publisher.ProfitReleaseRequestMessagePublisher;
import kr.system.reselling.shoes.service.integration.domain.ports.output.message.publisher.ProductApprovalRequestMessagePublisher;
import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@ConditionalOnBean({ProductApprovalRequestMessagePublisher.class, ProfitReleaseRequestMessagePublisher.class})
public class ObservationOutboxScheduler implements OutboxScheduler {

    private final ObservationOutboxHelper observationOutboxHelper;

    private final ProductApprovalRequestMessagePublisher approvalRequestMessagePublisher;

    private final IntegrationCreateResponseMessagePublisher responseMessagePublisher;

    private final ProfitReleaseRequestMessagePublisher profitReleaseRequestMessagePublisher;

    @Override
    @Transactional
    @Scheduled(
            fixedDelayString = "${integration-service.outbox-scheduler-fixed-rate:10000}",
            initialDelayString = "${integration-service.outbox-scheduler-initial-delay:10000}"
    )
    public void processOutboxMessage() {
        observationOutboxHelper
                .getApprovalMessageByOutboxStatusAndSagaStatusIn(OutboxStatus.STARTED, SagaStatus.PROCESSING)
                .ifPresent(messages -> messages.forEach(this::publishApprovalMessage));
        observationOutboxHelper
                .getObservationMessageByOutboxStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publishObservationMessage));
        observationOutboxHelper
                .getProfitReleaseMessagesByOutboxStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publishProfitReleaseMessage));
    }

    private void publishApprovalMessage(final @NonNull ObservationOutboxMessage message) {
        approvalRequestMessagePublisher.publish(message, observationOutboxHelper::updateOutboxMessage);
    }

    private void publishObservationMessage(final @NonNull ObservationOutboxMessage message) {
        responseMessagePublisher.publish(message, observationOutboxHelper::updateOutboxMessage);
    }

    private void publishProfitReleaseMessage(final @NonNull ObservationOutboxMessage message) {
        profitReleaseRequestMessagePublisher.publish(message, observationOutboxHelper::updateOutboxMessage);
    }
}
