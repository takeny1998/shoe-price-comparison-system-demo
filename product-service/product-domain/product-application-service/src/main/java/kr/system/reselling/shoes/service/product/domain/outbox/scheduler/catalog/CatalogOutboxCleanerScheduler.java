package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.catalog;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class CatalogOutboxCleanerScheduler implements OutboxScheduler {

    private final CatalogOutboxHelper outboxHelper;

    @Override
    @Transactional
    @Scheduled(cron = "@midnight")
    public void processOutboxMessage() {
        outboxHelper.deleteByStatus(OutboxStatus.COMPLETED);
    }
}
