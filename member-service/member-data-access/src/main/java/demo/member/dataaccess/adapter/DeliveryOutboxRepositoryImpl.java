package demo.member.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository.Delivery;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class DeliveryOutboxRepositoryImpl implements DeliveryOutboxRepository {
    private final MemberMemoryTransaction transaction;

    @Override
    public void saveDelivery(final Delivery delivery) {
        synchronized (transaction) {
            transaction.state.pendingDeliveries().save(delivery.messageId(), delivery);
        }
    }

    @Override
    public List<Delivery> findDeliveriesByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state.pendingDeliveries().findByStatus(status);
        }
    }

    @Override
    public void updateDeliveryStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state.pendingDeliveries().updateStatus(messageId, status);
        }
    }

    @Override
    public boolean deliveryCompleted(final UUID messageId) {
        synchronized (transaction) {
            return transaction.state.pendingDeliveries().hasStatus(messageId, OutboxStatus.COMPLETED);
        }
    }
}
