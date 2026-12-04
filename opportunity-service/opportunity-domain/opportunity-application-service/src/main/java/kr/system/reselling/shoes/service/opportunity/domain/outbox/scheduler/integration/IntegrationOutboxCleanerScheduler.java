package kr.system.reselling.shoes.service.opportunity.domain.outbox.scheduler.integration;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class IntegrationOutboxCleanerScheduler implements OutboxScheduler {

    private final IntegrationOutboxHelper outboxHelper;

    @Override
    @Transactional
    @Scheduled(cron = "@midnight")
    public void processOutboxMessage() {
        outboxHelper.getByOutboxStatus(OutboxStatus.COMPLETED)
                .filter(messages -> !messages.isEmpty())
                .ifPresent(messages -> outboxHelper.deleteByOutboxStatus(OutboxStatus.COMPLETED));
    }
}
