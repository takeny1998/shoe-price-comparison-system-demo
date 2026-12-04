package kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation;

import kr.system.reselling.shoes.outbox.OutboxScheduler;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class ObservationOutboxCleanerScheduler implements OutboxScheduler {

    private final ObservationOutboxHelper outboxHelper;

    @Override
    @Transactional
    @Scheduled(cron = "@midnight")
    public void processOutboxMessage() {
        outboxHelper.getApprovalMessageByOutboxStatusAndSagaStatusIn(OutboxStatus.COMPLETED, SagaStatus.SUCCEEDED, SagaStatus.FAILED, SagaStatus.COMPENSATED).filter(messages -> !messages.isEmpty())
                .ifPresent(messages -> outboxHelper.deleteApprovalMessageByOutboxStatusAndSagaStatusIn(
                        OutboxStatus.COMPLETED, SagaStatus.SUCCEEDED, SagaStatus.FAILED, SagaStatus.COMPENSATED)
                );

        outboxHelper.getObservationMessageByOutboxStatus(OutboxStatus.COMPLETED)
                .filter(messages -> !messages.isEmpty())
                .ifPresent(messages -> outboxHelper.deleteObservationMessageByOutboxStatus(OutboxStatus.COMPLETED));

        outboxHelper.getProfitReleaseMessagesByOutboxStatus(OutboxStatus.COMPLETED)
                .filter(messages -> !messages.isEmpty())
                .ifPresent(messages -> outboxHelper.deleteProfitReleaseMessagesByOutboxStatus(OutboxStatus.COMPLETED));
    }
}
