package kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.notification;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import static kr.system.reselling.shoes.flow.member.FlowConstants.PROFITABILITY_NOTIFICATION_FLOW_NAME;

@Component
@RequiredArgsConstructor
public class NotificationOutboxCleanerScheduler implements OutboxScheduler {

    private final NotificationOutboxHelper outboxHelper;

    @Override
    @Transactional
    @Scheduled(cron = "@midnight")
    public void processOutboxMessage() {
        outboxHelper.findByTypeAndOutboxStatus(
                        PROFITABILITY_NOTIFICATION_FLOW_NAME,
                        OutboxStatus.COMPLETED)
                .filter(messages -> !messages.isEmpty())
                .ifPresent(messages -> outboxHelper.deleteByTypeAndOutboxStatus(
                        PROFITABILITY_NOTIFICATION_FLOW_NAME,
                        OutboxStatus.COMPLETED));
    }
}
