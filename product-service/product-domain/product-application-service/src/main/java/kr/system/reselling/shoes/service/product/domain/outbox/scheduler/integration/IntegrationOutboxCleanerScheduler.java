package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration;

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
        cleanRequestOutboxMessages();
        cleanApprovalResponseOutboxMessages();
    }

    private void cleanRequestOutboxMessages() {
        final boolean existToClean = outboxHelper.getRequestOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED).isPresent();

        if (!existToClean) return;
        outboxHelper.deleteRequestOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED);
    }

    private void cleanApprovalResponseOutboxMessages() {

        final boolean existToClean = outboxHelper
                .getApprovalResponseOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED)
                .isPresent();

        if (!existToClean) return;

        outboxHelper.deleteApprovalResponseOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED);
    }
}
