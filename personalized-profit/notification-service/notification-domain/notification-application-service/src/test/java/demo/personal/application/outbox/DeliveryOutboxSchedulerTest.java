package demo.personal.application.outbox;

import demo.personal.application.ports.output.DeliveryOutbox;
import demo.personal.application.ports.output.DeliveryPublisher;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest.Key;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeliveryOutboxSchedulerTest {
    private final DeliveryPublisher channel = mock(DeliveryPublisher.class);
    private final DeliveryOutbox outbox = mock(DeliveryOutbox.class);
    private final DeliveryOutboxScheduler scheduler = new DeliveryOutboxScheduler(outbox, channel);
    private final Quote.Calculated a = new Quote.Calculated(new Key("기회", "A"), 95, 55);
    private final Quote.Calculated b = new Quote.Calculated(new Key("기회", "B"), 100, 50);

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
        var failure = new IllegalStateException("완료 저장 실패");
        doThrow(failure).when(outbox).complete(a.key());
        assertSame(failure, assertThrows(IllegalStateException.class, scheduler::deliverPending));
    }
}
