package demo.integration.dataaccess.adapter;

import demo.outbox.OutboxStatus;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxDispatchRepositoryImpl implements IntegrationOutboxDispatchRepository {
    private final IntegrationMemoryTransaction transaction;

    @Override
    public List<Transmission<?>> findByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state.requests().findByStatus(status);
        }
    }

    @Override
    public void updateOutboxStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state.requests().updateStatus(messageId, status);
        }
    }
}
