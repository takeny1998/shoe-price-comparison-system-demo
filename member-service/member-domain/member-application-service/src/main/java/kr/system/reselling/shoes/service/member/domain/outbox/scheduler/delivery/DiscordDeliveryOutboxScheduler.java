package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.delivery;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.outbox.model.delivery.DeliveryOutboxMessage;
import kr.system.reselling.shoes.service.member.domain.ports.output.message.publisher.DiscordDeliveryMessagePublisher;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import static kr.system.reselling.shoes.flow.member.FlowConstants.PROFITABILITY_NOTIFICATION_FLOW_NAME;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(DiscordDeliveryMessagePublisher.class)
public class DiscordDeliveryOutboxScheduler implements OutboxScheduler {
    private final DeliveryOutboxHelper outboxHelper;
    private final DiscordDeliveryMessagePublisher publisher;

    @Override
    @Scheduled(fixedDelayString = "${member-service.delivery-outbox-scheduler-fixed-rate:10000}",
            initialDelayString = "${member-service.delivery-outbox-scheduler-initial-delay:10000}")
    public void processOutboxMessage() {
        outboxHelper.findByTypeAndChannelAndOutboxStatus(
                        PROFITABILITY_NOTIFICATION_FLOW_NAME,
                        NotificationChannel.DISCORD,
                        OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull DeliveryOutboxMessage message) {
        publisher.publish(message, outboxHelper::updateOutboxMessage);
    }
}
