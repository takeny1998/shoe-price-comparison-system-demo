package kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.contribution;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.ports.output.message.publisher.IntegrationContributionRequestMessagePublisher;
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
@ConditionalOnBean(IntegrationContributionRequestMessagePublisher.class)
public class IntegrationContributionOutboxScheduler implements OutboxScheduler {

    private final IntegrationContributionOutboxHelper outboxHelper;
    private final IntegrationContributionRequestMessagePublisher publisher;

    @Override
    @Transactional
    @Scheduled(fixedDelayString = "${integration-service.outbox-scheduler-fixed-rate:10000}", initialDelayString = "${integration-service.outbox-scheduler-initial-delay:10000}")
    public void processOutboxMessage() {
        outboxHelper.getByOutboxStatusAndSagaStatus(
                        OutboxStatus.STARTED,
                        SagaStatus.STARTED,
                        SagaStatus.COMPENSATING)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull IntegrationContributionOutboxMessage message) {
        publisher.publish(message, outboxHelper::updateOutboxMessage);
    }
}
