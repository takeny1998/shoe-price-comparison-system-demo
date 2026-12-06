package demo.opportunity.dataaccess.adapter;

import demo.outbox.OutboxStatus;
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
            transaction.state.pendingResponses().queue(response.messageId(), response);
        }
    }

    @Override
    public void saveResponse(final ContributionResponse response) {
        synchronized (transaction) {
            final ResponseKey key = new ResponseKey(response.sagaId(), response.status() == ContributionStatus.CANCELLED);
            transaction.state.responses().put(key, response);
            transaction.state.pendingResponses().save(response.messageId(), response);
        }
    }

    @Override
    public List<ContributionResponse> findResponsesByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state.pendingResponses().findByStatus(status);
        }
    }

    @Override
    public void updateResponseStatus(final ContributionResponse response, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state.pendingResponses().updateStatus(response.messageId(), status);
        }
    }
}
