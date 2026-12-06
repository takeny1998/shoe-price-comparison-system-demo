package demo.member.dataaccess.adapter;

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
            transaction.state.pendingDeliveries().put(delivery.messageId(), delivery);
        }
    }

    @Override
    public List<Delivery> pendingDeliveries() {
        synchronized (transaction) {
            return List.copyOf(transaction.state.pendingDeliveries().values());
        }
    }

    @Override
    public void markDeliveryCompleted(final UUID messageId) {
        synchronized (transaction) {
            if (transaction.state.pendingDeliveries().remove(messageId) != null) {
                transaction.state.completedDeliveries().add(messageId);
            }
        }
    }

    @Override
    public boolean deliveryCompleted(final UUID messageId) {
        synchronized (transaction) {
            return transaction.state.completedDeliveries().contains(messageId);
        }
    }
}
