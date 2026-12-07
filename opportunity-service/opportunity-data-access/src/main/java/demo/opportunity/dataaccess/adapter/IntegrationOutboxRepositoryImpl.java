package demo.opportunity.dataaccess.adapter;

import demo.common.domain.valueobject.ContributionStatus;
import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository;
import demo.opportunity.dataaccess.adapter.OpportunityMemoryTransaction.ResponseKey;
import demo.opportunity.dataaccess.mapper.IntegrationOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxRepositoryImpl implements IntegrationOutboxRepository {
    private final OpportunityMemoryTransaction transaction;
    private final IntegrationOutboxDataAccessMapper mapper = new IntegrationOutboxDataAccessMapper();

    @Override
    public Optional<IntegrationOutboxMessage> findResponse(final UUID sagaId, final List<ContributionStatus> contributionStatuses) {
        synchronized (transaction) {
            return transaction.state().responses().values().stream()
                    .filter(snapshot -> snapshot.type().equals(IntegrationOutboxMessage.INTEGRATION_SAGA_NAME))
                    .filter(snapshot -> snapshot.sagaId().equals(sagaId) && contributionStatuses.contains(snapshot.payload().status()))
                    .findFirst()
                    .map(mapper::toDomain);
        }
    }

    @Override
    public void queueResponse(final IntegrationOutboxMessage response) {
        synchronized (transaction) {
            transaction.state().pendingResponses().queue(response.messageId(), mapper.toSnapshot(response));
        }
    }

    @Override
    public void saveResponse(final IntegrationOutboxMessage response) {
        synchronized (transaction) {
            final ResponseKey key = new ResponseKey(response.sagaId(), response.payload().status() == ContributionStatus.CANCELLED);
            transaction.state().responses().put(key, mapper.toSnapshot(response));
            transaction.state().pendingResponses().save(response.messageId(), mapper.toSnapshot(response));
        }
    }

    @Override
    public List<IntegrationOutboxMessage> findResponsesByOutboxStatus(final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().pendingResponses().findByStatus(status).stream()
                    .filter(snapshot -> snapshot.type().equals(IntegrationOutboxMessage.INTEGRATION_SAGA_NAME))
                    .map(mapper::toDomain)
                    .toList();
        }
    }

    @Override
    public void updateResponseStatus(final IntegrationOutboxMessage response, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().pendingResponses().updateStatus(response.messageId(), status);
        }
    }
}
