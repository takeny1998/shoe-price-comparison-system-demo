package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.subscriptionchannel;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.outbox.model.subscriptionchannel.SubscriptionChannelOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.ports.output.message.publisher.SubscriptionChannelMessagePublisher;
import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(SubscriptionChannelMessagePublisher.class)
public class SubscriptionChannelOutboxScheduler implements OutboxScheduler {

    private final SubscriptionChannelOutboxHelper outboxHelper;

    private final SubscriptionChannelMessagePublisher publisher;

    @Override
    @Scheduled(fixedRateString = "${member-service.outbox-scheduler-fixed-rate:10000}",
            initialDelayString = "${member-service.outbox-scheduler-initial-delay:10000}")
    public void processOutboxMessage() {
        outboxHelper.getSubscriptionChannelOutboxMessageByOutboxStatus(OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull SubscriptionChannelOutboxMessage message) {
        publisher.publish(message, outboxHelper::updateOutboxMessage);
    }
}
