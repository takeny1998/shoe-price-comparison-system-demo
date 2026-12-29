package demo.market.application.outbox.scheduler.comparison;

import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.application.ports.output.repository.ComparisonOutboxRepository;
import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;

class ComparisonOutboxSchedulerTest {
    @Test
    void isolatesExecutionFailureAndContinuesPendingWork() {
        var port = mock(ComparisonMessageListener.class);
        var repository = mock(ComparisonOutboxRepository.class);
        var first = new UpdateId(UUID.randomUUID());
        var second = new UpdateId(UUID.randomUUID());
        when(repository.findByOutboxStatus(OutboxStatus.STARTED)).thenReturn(List.of(
                new ComparisonOutboxMessage(first, OutboxStatus.STARTED),
                new ComparisonOutboxMessage(second, OutboxStatus.STARTED)));
        when(repository.findById(first)).thenReturn(Optional.of(new ComparisonOutboxMessage(first, OutboxStatus.STARTED)));
        doThrow(new IllegalStateException("저장 실패")).when(port)
                .compare(new ComparisonMessageListener.ComparisonRequest(first));
        new ComparisonOutboxScheduler(new ComparisonOutboxHelper(repository), port).processOutboxMessage();
        verify(repository).save(new ComparisonOutboxMessage(first, OutboxStatus.FAILED));
        verify(repository, never()).save(argThat(message -> message.updateId().equals(second)));
        verify(port).compare(new ComparisonMessageListener.ComparisonRequest(second));
    }
}
