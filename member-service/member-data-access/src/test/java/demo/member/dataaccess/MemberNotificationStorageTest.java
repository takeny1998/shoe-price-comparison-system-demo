package demo.member.dataaccess;

import demo.transaction.memory.MemoryTransactionManager;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.outbox.model.delivery.DiscordDeliveryPayload;
import demo.member.application.outbox.model.opportunity.OpportunityPayload;
import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.member.application.mapper.NotificationDataMapper;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.dataaccess.adapter.DeliveryOutboxRepositoryImpl;
import demo.member.dataaccess.adapter.MemberMemoryTransaction;
import demo.member.dataaccess.adapter.NotificationRepositoryImpl;
import demo.member.dataaccess.adapter.OpportunityOutboxRepositoryImpl;
import demo.member.dataaccess.adapter.ProductOutboxRepositoryImpl;
import demo.member.dataaccess.mapper.DeliveryOutboxDataAccessMapper;
import demo.member.dataaccess.mapper.NotificationDataAccessMapper;
import demo.member.dataaccess.mapper.OpportunityOutboxDataAccessMapper;
import demo.member.dataaccess.mapper.ProductOutboxDataAccessMapper;
import demo.member.domain.entity.Notification;
import demo.member.domain.valueobject.NotificationId;
import demo.member.domain.valueobject.NotificationStatus;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class MemberNotificationStorageTest {
    @Test
    void preservesTheDeliveryAndReceiptIdentitiesAcrossCompletionAndReplay() {
        final MemberMemoryTransaction transaction = new MemberMemoryTransaction();
        final TransactionTemplate boundary = new TransactionTemplate(new MemoryTransactionManager(transaction));
        final NotificationRepositoryImpl notificationRepository = new NotificationRepositoryImpl(transaction, new NotificationDataAccessMapper());
        final ProductOutboxRepositoryImpl memberCalculations = new ProductOutboxRepositoryImpl(transaction, new ProductOutboxDataAccessMapper());
        final OpportunityOutboxRepositoryImpl memberReceipts = new OpportunityOutboxRepositoryImpl(transaction, new OpportunityOutboxDataAccessMapper());
        final DeliveryOutboxRepositoryImpl memberDeliveries = new DeliveryOutboxRepositoryImpl(transaction, new DeliveryOutboxDataAccessMapper());
        final MemberId member = new MemberId(UUID.randomUUID());
        final UUID profit = UUID.randomUUID();
        final CreationRequest candidate = candidate(member, profit, UUID.randomUUID());
        final ProductOutboxMessage calculation = new ProductOutboxMessage(UUID.randomUUID(), UUID.randomUUID(),
                new NotificationDataMapper().toProductPayload(candidate, MembershipGrade.LEVEL_1), SagaStatus.STARTED);
        final Notification notification = new Notification(new NotificationId(UUID.randomUUID()), member, profit, NotificationStatus.SATISFIED,
                Optional.of(candidate.buyingPrice()), Optional.of(candidate.sellingPrice()), Instant.parse("2026-12-05T04:00:00Z"), List.of());
        final OpportunityOutboxMessage receipt = new OpportunityOutboxMessage(UUID.randomUUID(), candidate.flowId(), calculation.sagaId(), new OpportunityPayload(profit, member,
                notification.id().value(), notification.status()));
        final DeliveryOutboxMessage delivery = new DeliveryOutboxMessage(UUID.randomUUID(), new DiscordDeliveryPayload(notification.id().value(), member, notification.profit().orElseThrow()));
        boundary.executeWithoutResult(status -> {
            memberCalculations.start(calculation);
            memberCalculations.updateCalculationStatus(calculation.messageId(), OutboxStatus.COMPLETED);
        });
        assertEquals(List.of(calculation), memberCalculations.findCalculationsByOutboxStatus(OutboxStatus.COMPLETED));
        final ProductOutboxMessage succeeded = new ProductOutboxMessage(calculation.messageId(), calculation.sagaId(), calculation.payload(),
                SagaStatus.SUCCEEDED);
        final Runnable writes = () -> {
            notificationRepository.save(notification);
            memberDeliveries.saveDelivery(delivery);
            memberReceipts.saveReceipt(receipt);
            memberCalculations.saveSaga(succeeded);
        };
        assertThrows(IllegalTransactionStateException.class, () -> notificationRepository.save(notification));
        assertTrue(notificationRepository.findNotification(member, profit).isEmpty());
        assertThrows(IllegalStateException.class, () -> boundary.executeWithoutResult(status -> {
            writes.run();
            throw new IllegalStateException("확정 전 실패");
        }));
        assertTrue(notificationRepository.findNotification(member, profit).isEmpty());
        assertTrue(memberReceipts.findReceipt(candidate).isEmpty());
        assertTrue(memberReceipts.findReceiptsByOutboxStatus(OutboxStatus.STARTED).isEmpty());
        assertTrue(memberDeliveries.findDeliveriesByOutboxStatus(OutboxStatus.STARTED).isEmpty());
        assertEquals(Optional.of(calculation), memberCalculations.findBySagaIdAndSagaStatus(calculation.sagaId(), SagaStatus.STARTED));

        boundary.executeWithoutResult(status -> writes.run());
        assertEquals(notification.id(), notificationRepository.findNotification(member, profit).orElseThrow().id());
        assertTrue(memberCalculations.findBySagaIdAndSagaStatus(calculation.sagaId(), SagaStatus.STARTED).isEmpty());
        assertEquals(Optional.of(succeeded), memberCalculations.findBySagaIdAndSagaStatus(calculation.sagaId(), SagaStatus.SUCCEEDED));
        assertEquals(List.of(delivery), memberDeliveries.findDeliveriesByOutboxStatus(OutboxStatus.STARTED));
        boundary.executeWithoutResult(status -> memberDeliveries.updateDeliveryStatus(delivery.messageId(), OutboxStatus.COMPLETED));
        boundary.executeWithoutResult(status -> memberDeliveries.updateDeliveryStatus(delivery.messageId(), OutboxStatus.COMPLETED));
        assertTrue(memberDeliveries.deliveryCompleted(delivery.messageId()));
        assertTrue(memberDeliveries.findDeliveriesByOutboxStatus(OutboxStatus.STARTED).isEmpty());
        boundary.executeWithoutResult(status -> memberReceipts.updateReceiptStatus(receipt.messageId(), OutboxStatus.COMPLETED));
        boundary.executeWithoutResult(status -> memberReceipts.queueReceipt(memberReceipts.findReceipt(candidate).orElseThrow()));
        assertEquals(List.of(receipt), memberReceipts.findReceiptsByOutboxStatus(OutboxStatus.STARTED));
    }

    private CreationRequest candidate(final MemberId member, final UUID profit, final UUID flow) {
        return new CreationRequest(flow, profit, member, new ProductId(UUID.randomUUID()),
                new ObservationId(UUID.randomUUID()), new ProductId(UUID.randomUUID()), new ObservationId(UUID.randomUUID()),
                new Money(BigDecimal.TEN), new Money(BigDecimal.valueOf(20)));
    }
}
