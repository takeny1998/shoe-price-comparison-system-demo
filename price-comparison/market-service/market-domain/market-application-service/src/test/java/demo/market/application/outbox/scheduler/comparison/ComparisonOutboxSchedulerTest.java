package demo.market.application.outbox.scheduler.comparison;

import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class ComparisonOutboxSchedulerTest {
    @Test
    void isolatesExecutionFailureAndContinuesPendingWork() {
        var port = mock(ComparisonMessageListener.class);
        var helper = mock(ComparisonOutboxHelper.class);
        var first = new UpdateId(UUID.randomUUID());
        var second = new UpdateId(UUID.randomUUID());
        when(helper.findByOutboxStatus(OutboxStatus.STARTED)).thenReturn(List.of(
                new ComparisonOutboxMessage(first, OutboxStatus.STARTED),
                new ComparisonOutboxMessage(second, OutboxStatus.STARTED)));
        doThrow(new IllegalStateException("저장 실패")).when(port)
                .compare(new ComparisonMessageListener.ComparisonRequest(first));
        new ComparisonOutboxScheduler(helper, port).processOutboxMessage();
        verify(helper).recordFailure(first);
        verify(helper, never()).recordFailure(second);
        verify(port).compare(new ComparisonMessageListener.ComparisonRequest(second));
    }
}
