package demo.notification.application.outbox.scheduler;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.notification.application.ports.output.message.publisher.DeliveryMessagePublisher;
import demo.notification.application.ports.output.repository.DeliveryOutboxRepository;
import demo.notification.domain.entity.QuoteRequest.Key;
import demo.notification.domain.valueobject.Quote;

import org.junit.jupiter.api.Test;

import java.util.List;

class DeliveryOutboxSchedulerTest {
    private final DeliveryMessagePublisher channel = mock(DeliveryMessagePublisher.class);
    private final DeliveryOutboxRepository outbox = mock(DeliveryOutboxRepository.class);
    private final DeliveryOutboxScheduler scheduler = new DeliveryOutboxScheduler(outbox, channel);
    private final Quote.Calculated a =
            Quote.Calculated.builder().key(new Key("기회", "A")).netCostWon(95).profitWon(55).build();
    private final Quote.Calculated b =
            Quote.Calculated.builder()
                    .key(new Key("기회", "B"))
                    .netCostWon(100)
                    .profitWon(50)
                    .build();

    @Test
    void deliveryExceptionLeavesOnlyTheInterruptedMemberPending() {
        when(outbox.pending()).thenReturn(List.of(a, b)).thenReturn(List.of(a));
        when(channel.send(a)).thenThrow(new IllegalStateException("전송 중단")).thenReturn(true);
        when(channel.send(b)).thenReturn(true);
        assertEquals(List.of(b.key()), scheduler.deliverPending());
        verify(outbox, never()).complete(a.key());
        verify(outbox).complete(b.key());
        assertEquals(List.of(a.key()), scheduler.deliverPending());
        verify(outbox).complete(a.key());
        verify(channel, times(2)).send(a);
        verify(channel).send(b);
    }

    @Test
    void doesNotTreatAStorageFailureAsATransportFailure() {
        when(outbox.pending()).thenReturn(List.of(a));
        when(channel.send(a)).thenReturn(true);
        IllegalStateException failure = new IllegalStateException("완료 저장 실패");
        doThrow(failure).when(outbox).complete(a.key());
        assertSame(failure, assertThrows(IllegalStateException.class, scheduler::deliverPending));
    }
}
