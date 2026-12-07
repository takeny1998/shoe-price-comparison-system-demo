package demo.member.messaging;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.outbox.model.delivery.DiscordDeliveryPayload;
import demo.member.application.outbox.scheduler.delivery.DeliveryOutboxHelper;
import demo.member.application.outbox.scheduler.delivery.DiscordDeliveryOutboxScheduler;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.messaging.mapper.NotificationMessagingDataMapper;
import demo.member.messaging.publisher.memory.DiscordDeliveryMemoryPublisher;
import demo.outbox.OutboxStatus;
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
        final DeliveryOutboxMessage first = delivery();
        final DeliveryOutboxMessage second = delivery();
        when(store.findDeliveriesByOutboxStatus(OutboxStatus.STARTED)).thenReturn(List.of(first, second), List.of(first));
        final IllegalStateException transportFailure = new IllegalStateException("모의 전송 장애");
        final AtomicBoolean failFirst = new AtomicBoolean(true);
        final List<UUID> attempts = new ArrayList<>();
        final DiscordDeliveryMemoryPublisher transport = new DiscordDeliveryMemoryPublisher(pending -> {
            attempts.add(pending.messageId());
            if (pending.messageId().equals(first.messageId()) && failFirst.get()) {
                throw transportFailure;
            }
            return true;
        }, new NotificationMessagingDataMapper());
        final DiscordDeliveryOutboxScheduler scheduler = new DiscordDeliveryOutboxScheduler(new DeliveryOutboxHelper(store), transport);
        scheduler.processOutboxMessage();
        verify(store, never()).updateDeliveryStatus(first.messageId(), OutboxStatus.COMPLETED);
        verify(store).updateDeliveryStatus(second.messageId(), OutboxStatus.COMPLETED);
        assertEquals(first.messageId(), transport.failures().getFirst().messageId());
        assertSame(transportFailure, transport.failures().getFirst().cause());

        failFirst.set(false);
        scheduler.processOutboxMessage();
        verify(store).updateDeliveryStatus(first.messageId(), OutboxStatus.COMPLETED);
        assertEquals(List.of(first.messageId(), second.messageId(), first.messageId()), attempts);
        assertTrue(transport.failures().isEmpty());
    }

    @Test
    void completionStorageFailureIsNotHandledAsTransportFailure() {
        final DeliveryOutboxRepository store = mock(DeliveryOutboxRepository.class);
        final DeliveryOutboxMessage pending = delivery();
        when(store.findDeliveriesByOutboxStatus(OutboxStatus.STARTED)).thenReturn(List.of(pending));
        final IllegalStateException storageFailure = new IllegalStateException("완료 저장 실패");
        doThrow(storageFailure).when(store).updateDeliveryStatus(pending.messageId(), OutboxStatus.COMPLETED);
        final DiscordDeliveryMemoryPublisher transport = new DiscordDeliveryMemoryPublisher(ignored -> true, new NotificationMessagingDataMapper());
        final DiscordDeliveryOutboxScheduler scheduler = new DiscordDeliveryOutboxScheduler(new DeliveryOutboxHelper(store), transport);
        assertSame(storageFailure, assertThrows(IllegalStateException.class, scheduler::processOutboxMessage));
        assertTrue(transport.failures().isEmpty());
    }

    private DeliveryOutboxMessage delivery() {
        return new DeliveryOutboxMessage(UUID.randomUUID(), new DiscordDeliveryPayload(UUID.randomUUID(), new MemberId(UUID.randomUUID()), new Money(BigDecimal.TEN)));
    }
}
