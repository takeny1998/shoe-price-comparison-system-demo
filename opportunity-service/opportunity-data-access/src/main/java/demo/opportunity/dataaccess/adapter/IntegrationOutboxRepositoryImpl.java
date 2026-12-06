package demo.opportunity.dataaccess.adapter;

import demo.common.domain.valueobject.ContributionStatus;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse;
import demo.opportunity.dataaccess.adapter.OpportunityMemoryTransaction.ResponseKey;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxRepositoryImpl implements IntegrationOutboxRepository {
    private final OpportunityMemoryTransaction transaction;

    @Override
    public Optional<ContributionResponse> findResponse(final UUID sagaId, final boolean cancellation) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state.responses().get(new ResponseKey(sagaId, cancellation)));
        }
    }

    @Override
    public void queueResponse(final ContributionResponse response) {
        synchronized (transaction) {
            transaction.state.pendingResponses().putIfAbsent(response.messageId(), response);
        }
    }

    @Override
    public void saveResponse(final ContributionResponse response) {
        synchronized (transaction) {
            final ResponseKey key = new ResponseKey(response.sagaId(), response.status() == ContributionStatus.CANCELLED);
            transaction.state.responses().put(key, response);
            transaction.state.pendingResponses().put(response.messageId(), response);
        }
    }

    @Override
    public List<ContributionResponse> pendingResponses() {
        synchronized (transaction) {
            return List.copyOf(transaction.state.pendingResponses().values());
        }
    }

    @Override
    public void markResponsePublished(final ContributionResponse response) {
        synchronized (transaction) {
            transaction.state.pendingResponses().remove(response.messageId());
        }
    }
}
