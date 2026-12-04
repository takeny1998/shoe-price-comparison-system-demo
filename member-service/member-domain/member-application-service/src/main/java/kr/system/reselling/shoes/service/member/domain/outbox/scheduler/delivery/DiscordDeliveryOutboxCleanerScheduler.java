package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.delivery;

import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import static kr.system.reselling.shoes.flow.member.FlowConstants.PROFITABILITY_NOTIFICATION_FLOW_NAME;

@Component
@RequiredArgsConstructor
public class DiscordDeliveryOutboxCleanerScheduler {
    private final DeliveryOutboxHelper outboxHelper;

    @Transactional
    @Scheduled(cron = "${member-service.delivery-outbox-cleaner-cron:0 0 1 * * *}")
    public void clean() {
        outboxHelper.deleteByTypeAndChannelAndOutboxStatus(
                PROFITABILITY_NOTIFICATION_FLOW_NAME,
                NotificationChannel.DISCORD,
                OutboxStatus.COMPLETED);
    }
}
