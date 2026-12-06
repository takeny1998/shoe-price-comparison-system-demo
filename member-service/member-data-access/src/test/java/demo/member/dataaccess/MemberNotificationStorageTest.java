package demo.member.dataaccess;

import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.member.application.ports.input.NotificationMessageListener.NotificationCreationRequest;
import demo.member.application.ports.output.MemberCalculationOutbox.CalculationRequest;
import demo.member.application.ports.output.MemberDeliveryOutbox.Delivery;
import demo.member.application.ports.output.MemberReceiptOutbox.Receipt;
import demo.member.domain.Notification;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MemberNotificationStorageTest {
    @Test
    void preservesTheDeliveryAndReceiptIdentitiesAcrossCompletionAndReplay() {
        final MemoryNotificationRepository store = new MemoryNotificationRepository();
        final MemberId member = new MemberId(UUID.randomUUID());
        final UUID profit = UUID.randomUUID();
        final NotificationCreationRequest candidate = candidate(member, profit, UUID.randomUUID());
        final CalculationRequest calculation = new CalculationRequest(UUID.randomUUID(), UUID.randomUUID(),
                candidate, MembershipGrade.LEVEL_1);
        final Notification notification = new Notification(UUID.randomUUID(), member, profit, Notification.Status.SATISFIED,
                Optional.of(candidate.buyingPrice()), Optional.of(candidate.sellingPrice()), Instant.parse("2026-12-05T04:00:00Z"), List.of());
        final Receipt receipt = new Receipt(UUID.randomUUID(), candidate.flowId(), calculation.sagaId(), profit, member,
                notification.id(), notification.status());
        final Delivery delivery = new Delivery(UUID.randomUUID(), notification.id(), member, notification.profit().orElseThrow());
        store.start(calculation);
        final Runnable writes = () -> {
            store.save(notification);
            store.saveDelivery(delivery);
            store.saveReceipt(receipt);
            store.markCompleted(calculation.sagaId());
        };
        assertThrows(IllegalStateException.class, () -> store.execute(() -> {
            writes.run();
            throw new IllegalStateException("확정 전 실패");
        }));
        assertTrue(store.findNotification(member, profit).isEmpty());
        assertTrue(store.findReceipt(candidate).isEmpty());
        assertTrue(store.pendingReceipts().isEmpty());
        assertTrue(store.pendingDeliveries().isEmpty());
        assertEquals(Optional.of(calculation), store.findStarted(calculation.sagaId()));

        store.execute(writes);
        assertEquals(notification.id(), store.findNotification(member, profit).orElseThrow().id());
        assertTrue(store.findStarted(calculation.sagaId()).isEmpty());
        assertEquals(List.of(delivery), store.pendingDeliveries());
        store.markDeliveryCompleted(delivery.messageId());
        store.markDeliveryCompleted(delivery.messageId());
        assertTrue(store.deliveryCompleted(delivery.messageId()));
        assertTrue(store.pendingDeliveries().isEmpty());
        store.markReceiptPublished(receipt.messageId());
        store.queueReceipt(store.findReceipt(candidate).orElseThrow());
        assertEquals(List.of(receipt), store.pendingReceipts());
    }

    private NotificationCreationRequest candidate(final MemberId member, final UUID profit, final UUID flow) {
        return new NotificationCreationRequest(flow, profit, member, new ProductId(UUID.randomUUID()),
                new ObservationId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), new Money(BigDecimal.valueOf(20)));
    }
}
