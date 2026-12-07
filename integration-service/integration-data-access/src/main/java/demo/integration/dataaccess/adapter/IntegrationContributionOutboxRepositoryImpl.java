package demo.integration.dataaccess.adapter;

import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
import demo.integration.dataaccess.mapper.IntegrationContributionOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import demo.outbox.memory.MemoryOutbox;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionOutboxRepositoryImpl implements IntegrationContributionOutboxRepository {
    private final IntegrationMemoryTransaction transaction;
    private final IntegrationContributionOutboxDataAccessMapper mapper;

    @Override
    public Optional<ContributionSaga> findContributionSaga(final UUID sagaId) {
        return transaction.state().contributions().findAll().stream()
                .filter(message -> message.type().equals(IntegrationContributionOutboxMessage.INTEGRATION_SAGA_NAME))
                .map(IntegrationContributionOutboxDataAccessMapper.Snapshot::saga)
                .filter(saga -> saga.sagaId().equals(sagaId)).findFirst();
    }

    @Override
    public void saveContributionSaga(final ContributionSaga saga) {
        transaction.write(() -> {
            final MemoryOutbox<IntegrationContributionOutboxDataAccessMapper.Snapshot> outbox = transaction.state().contributions();
            outbox.findAll().stream()
                    .filter(snapshot -> snapshot.type().equals(IntegrationContributionOutboxMessage.INTEGRATION_SAGA_NAME))
                    .filter(snapshot -> snapshot.saga().sagaId().equals(saga.sagaId()))
                    .forEach(snapshot -> outbox.replaceMessage(snapshot.messageId(),
                            mapper.toSnapshot(mapper.toDomain(snapshot).withSaga(saga))));
        });
    }

    @Override
    public void saveContributionRequest(final IntegrationContributionOutboxMessage message) {
        transaction.write(() -> {
            transaction.state().contributions().queue(message.messageId(), mapper.toSnapshot(message));
        });
    }

    @Override
    public List<IntegrationContributionOutboxMessage> findContributionRequestsByStatus(final OutboxStatus status) {
        return transaction.state().contributions().findByStatus(status).stream()
                .filter(message -> message.type().equals(IntegrationContributionOutboxMessage.INTEGRATION_SAGA_NAME))
                .map(mapper::toDomain).toList();
    }

    @Override
    public void updateContributionRequestStatus(final UUID messageId, final OutboxStatus status) {
        transaction.write(() -> {
            transaction.state().contributions().updateStatus(messageId, status);
        });
    }
}
