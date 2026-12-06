package demo.integration.dataaccess.adapter;

import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository.ContributionSaga;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionOutboxRepositoryImpl implements IntegrationContributionOutboxRepository {
    private final IntegrationMemoryTransaction transaction;

    @Override
    public Optional<ContributionSaga> findContributionSaga(final UUID sagaId) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state.contributions().get(sagaId));
        }
    }

    @Override
    public void saveContributionSaga(final ContributionSaga saga) {
        synchronized (transaction) {
            transaction.state.contributions().put(saga.sagaId(), saga);
        }
    }

    @Override
    public void saveContributionRequest(final Transmission message) {
        synchronized (transaction) {
            transaction.state.requests().putIfAbsent(message.messageId(), message);
        }
    }
}
