package kr.system.reselling.shoes.service.catalog.domain.outbox.scheduler.product;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ProductOutboxCleanerScheduler implements OutboxScheduler {

    private final ProductOutboxHelper outboxHelper;

    @Override
    @Transactional
    @Scheduled(cron = "@midnight")
    public void processOutboxMessage() {
        outboxHelper.deleteCompleted();
    }
}
