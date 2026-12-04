package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.opportunity;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.ports.output.message.publisher.OpportunityResponseMessagePublisher;
import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(OpportunityResponseMessagePublisher.class)
public class OpportunityOutboxScheduler implements OutboxScheduler {

    private final OpportunityOutboxHelper outboxHelper;

    private final OpportunityResponseMessagePublisher publisher;

    @Override
    @Scheduled(fixedRateString = "${member-service.outbox-scheduler-fixed-rate:10000}",
            initialDelayString = "${member-service.outbox-scheduler-initial-delay:10000}")
    public void processOutboxMessage() {
        outboxHelper.getOpportunityOutboxMessageByOutboxStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull OpportunityOutboxMessage message) {
        publisher.publish(message, outboxHelper::updateOutboxMessage);
    }
}
