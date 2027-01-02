package demo.market.application.outbox.scheduler.comparison;

import static org.mockito.Mockito.*;

import demo.market.application.outbox.model.comparison.ComparisonOutboxMessage;
import demo.market.application.ports.input.message.listener.ComparisonMessageListener;
import demo.market.application.ports.output.repository.ComparisonOutboxRepository;
import demo.market.domain.valueobject.UpdateId;
import demo.outbox.OutboxStatus;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

class ComparisonOutboxSchedulerTest {
    @Test
    void isolatesExecutionFailureAndContinuesPendingWork() {
        ComparisonMessageListener port = mock(ComparisonMessageListener.class);
        ComparisonOutboxRepository repository = mock(ComparisonOutboxRepository.class);
        UpdateId first = new UpdateId(UUID.randomUUID());
        UpdateId second = new UpdateId(UUID.randomUUID());
        when(repository.findByOutboxStatus(OutboxStatus.STARTED)).thenReturn(List.of(
                ComparisonOutboxMessage.builder().updateId(first).outboxStatus(OutboxStatus.STARTED).build(),
                ComparisonOutboxMessage.builder().updateId(second).outboxStatus(OutboxStatus.STARTED).build()));
        when(repository.findById(first))
                .thenReturn(
                        Optional.of(
                                ComparisonOutboxMessage.builder()
                                        .updateId(first)
                                        .outboxStatus(OutboxStatus.STARTED)
                                        .build()));
        doThrow(new IllegalStateException("저장 실패")).when(port)
                .compare(new ComparisonMessageListener.ComparisonRequest(first));
        new ComparisonOutboxScheduler(new ComparisonOutboxHelper(repository), port).processOutboxMessage();
        verify(repository)
                .save(
                        ComparisonOutboxMessage.builder()
                                .updateId(first)
                                .outboxStatus(OutboxStatus.FAILED)
                                .build());
        verify(repository, never()).save(argThat(message -> message.updateId().equals(second)));
        verify(port).compare(new ComparisonMessageListener.ComparisonRequest(second));
    }
}
