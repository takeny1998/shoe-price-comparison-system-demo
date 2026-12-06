package demo.member.messaging;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.member.application.outbox.scheduler.DiscordDeliveryOutboxScheduler;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import demo.member.messaging.publisher.memory.DiscordDeliveryMemoryPublisher;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

final class DiscordDeliveryOutboxSchedulerTest {
    @Test
    void sendingExceptionKeepsTheFirstObligationAndAllowsTheSecondMemberToFinish() {
        final DeliveryOutboxRepository store = mock(DeliveryOutboxRepository.class);
        final Delivery first = delivery();
        final Delivery second = delivery();
        when(store.pendingDeliveries()).thenReturn(List.of(first, second), List.of(first));
        final IllegalStateException transportFailure = new IllegalStateException("모의 전송 장애");
        final AtomicBoolean failFirst = new AtomicBoolean(true);
        final List<UUID> attempts = new ArrayList<>();
        final DiscordDeliveryOutboxScheduler publisher = new DiscordDeliveryOutboxScheduler(store, new DiscordDeliveryMemoryPublisher(pending -> {
            attempts.add(pending.messageId());
            if (pending.equals(first) && failFirst.get()) {
                throw transportFailure;
            }
            return true;
        }));
        assertEquals(1, publisher.deliverPending());
        verify(store, never()).markDeliveryCompleted(first.messageId());
        verify(store).markDeliveryCompleted(second.messageId());
        assertEquals(first.messageId(), publisher.failures().getFirst().messageId());
        assertSame(transportFailure, publisher.failures().getFirst().cause());

        failFirst.set(false);
        assertEquals(1, publisher.deliverPending());
        verify(store).markDeliveryCompleted(first.messageId());
        assertEquals(List.of(first.messageId(), second.messageId(), first.messageId()), attempts);
        assertTrue(publisher.failures().isEmpty());
    }

    @Test
    void completionStorageFailureIsNotHandledAsTransportFailure() {
        final DeliveryOutboxRepository store = mock(DeliveryOutboxRepository.class);
        final Delivery pending = delivery();
        when(store.pendingDeliveries()).thenReturn(List.of(pending));
        final IllegalStateException storageFailure = new IllegalStateException("완료 저장 실패");
        doThrow(storageFailure).when(store).markDeliveryCompleted(pending.messageId());
        final DiscordDeliveryOutboxScheduler publisher = new DiscordDeliveryOutboxScheduler(store, new DiscordDeliveryMemoryPublisher(ignored -> true));
        assertSame(storageFailure, assertThrows(IllegalStateException.class, publisher::deliverPending));
        assertTrue(publisher.failures().isEmpty());
    }

    private Delivery delivery() {
        return new Delivery(UUID.randomUUID(), UUID.randomUUID(), new MemberId(UUID.randomUUID()), new Money(BigDecimal.TEN));
    }
}
