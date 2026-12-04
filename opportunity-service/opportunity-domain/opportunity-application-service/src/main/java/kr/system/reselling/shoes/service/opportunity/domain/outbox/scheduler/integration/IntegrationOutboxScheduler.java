package kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.integration;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.message.publisher.ContributionResponseMessagePublisher;
import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(ContributionResponseMessagePublisher.class)
public class IntegrationOutboxScheduler implements OutboxScheduler {

    private final IntegrationOutboxHelper outboxHelper;
    private final ContributionResponseMessagePublisher publisher;

    @Override
    @Transactional
    @Scheduled(fixedRateString = "${opportunity-service.outbox-scheduler-fixed-rate:10000}", initialDelayString = "${opportunity-service.outbox-scheduler-initial-delay:10000}")
    public void processOutboxMessage() {
        outboxHelper.getByOutboxStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull IntegrationOutboxMessage message) {
        publisher.publish(message, outboxHelper::updateOutboxMessage);
    }
}
