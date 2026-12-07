package demo.integration.dataaccess.adapter;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxDispatchRepositoryImpl implements IntegrationOutboxDispatchRepository {
    private final IntegrationMemoryTransaction transaction;

    @Override
    public List<IntegrationRequestOutboxMessage<?>> findByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().requests().findByStatus(status);
        }
    }

}
