package kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.notification;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.notification.NotificationOutboxMessage;
import kr.system.reselling.shoes.service.opportunity.domain.ports.output.message.publisher.ProfitNotificationMessagePublisher;
import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import static kr.system.reselling.shoes.flow.member.FlowConstants.PROFITABILITY_NOTIFICATION_FLOW_NAME;

@Component
@RequiredArgsConstructor
@ConditionalOnBean(ProfitNotificationMessagePublisher.class)
public class NotificationOutboxScheduler implements OutboxScheduler {

    private final NotificationOutboxHelper outboxHelper;
    private final ProfitNotificationMessagePublisher publisher;

    @Override
    @Transactional
    @Scheduled(fixedRateString = "${opportunity-service.outbox-scheduler-fixed-rate:10000}",
            initialDelayString = "${opportunity-service.outbox-scheduler-initial-delay:10000}")
    public void processOutboxMessage() {
        outboxHelper.findByTypeAndOutboxStatus(
                        PROFITABILITY_NOTIFICATION_FLOW_NAME,
                        OutboxStatus.STARTED)
                .ifPresent(messages -> messages.forEach(this::publish));
    }

    private void publish(final @NonNull NotificationOutboxMessage message) {
        publisher.publish(message, outboxHelper::updateOutboxMessage);
    }
}
