package demo.member.dataaccess.adapter;

import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.ports.output.repository.DeliveryOutboxRepository;
import demo.member.dataaccess.mapper.DeliveryOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class DeliveryOutboxRepositoryImpl implements DeliveryOutboxRepository {
    private final MemberMemoryTransaction transaction;
    private final DeliveryOutboxDataAccessMapper mapper = new DeliveryOutboxDataAccessMapper();

    @Override
    public void saveDelivery(final DeliveryOutboxMessage delivery) {
        synchronized (transaction) {
            transaction.state().pendingDeliveries().save(delivery.messageId(), mapper.toSnapshot(delivery));
        }
    }

    @Override
    public List<DeliveryOutboxMessage> findDeliveriesByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pendingDeliveries().findByStatus(status).stream()
                    .filter(snapshot -> snapshot.type().equals(DeliveryOutboxMessage.PROFITABILITY_NOTIFICATION_FLOW_NAME))
                    .map(mapper::toDomain)
                    .toList();
        }
    }

    @Override
    public void updateDeliveryStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().pendingDeliveries().updateStatus(messageId, status);
        }
    }

    @Override
    public boolean deliveryCompleted(final UUID messageId) {
        synchronized (transaction) {
            return transaction.state().pendingDeliveries().hasStatus(messageId, OutboxStatus.COMPLETED);
        }
    }
}
