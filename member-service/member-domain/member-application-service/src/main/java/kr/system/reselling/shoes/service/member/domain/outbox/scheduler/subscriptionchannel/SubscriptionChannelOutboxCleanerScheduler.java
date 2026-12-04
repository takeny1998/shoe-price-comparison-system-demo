package kr.system.reselling.shoes.service.member.domain.outbox.scheduler.subscriptionchannel;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class SubscriptionChannelOutboxCleanerScheduler implements OutboxScheduler {

    private final SubscriptionChannelOutboxHelper outboxHelper;

    @Override
    @Transactional
    @Scheduled(cron = "@midnight")
    public void processOutboxMessage() {
        outboxHelper.getSubscriptionChannelOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED)
                .filter(messages -> !messages.isEmpty())
                .ifPresent(messages -> outboxHelper
                        .deleteSubscriptionChannelOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED));
    }
}
