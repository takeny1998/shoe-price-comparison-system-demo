package demo.integration.dataaccess.adapter;

import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxDispatchRepositoryImpl implements IntegrationOutboxDispatchRepository {
    private final IntegrationMemoryTransaction transaction;

    @Override
    public List<Transmission> pending() {
        synchronized (transaction) {
            return List.copyOf(transaction.state.requests().values());
        }
    }

    @Override
    public void markPublished(final UUID messageId) {
        synchronized (transaction) {
            transaction.state.requests().remove(messageId);
        }
    }
}
