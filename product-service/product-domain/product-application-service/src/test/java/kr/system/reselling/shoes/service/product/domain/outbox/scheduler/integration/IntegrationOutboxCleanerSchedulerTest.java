package kr.system.reselling.shoes.service.product.domain.outbox.scheduler.integration;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationOutboxMessage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.*;

class IntegrationOutboxCleanerSchedulerTest {

    private final IntegrationOutboxHelper helper = mock(IntegrationOutboxHelper.class);
    private final IntegrationOutboxCleanerScheduler scheduler = new IntegrationOutboxCleanerScheduler(helper);

    @Test
    void requestsDeletionWhenCompletedApprovalResponsesExist() {
        when(helper.getRequestOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED))
                .thenReturn(Optional.empty());
        when(helper.getApprovalResponseOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED))
                .thenReturn(Optional.of(List.of(mock(IntegrationOutboxMessage.class))));

        scheduler.processOutboxMessage();

        verify(helper).getApprovalResponseOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED);
        verify(helper).deleteApprovalResponseOutboxMessageByOutboxStatus(OutboxStatus.COMPLETED);
        verify(helper, never()).deleteRequestOutboxMessageByOutboxStatus(any());
    }
}
