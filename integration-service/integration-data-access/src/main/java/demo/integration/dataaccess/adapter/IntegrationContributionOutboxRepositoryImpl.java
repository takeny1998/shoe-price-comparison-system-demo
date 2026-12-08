package demo.integration.dataaccess.adapter;

import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.application.ports.output.repository.IntegrationContributionOutboxRepository;
import demo.integration.dataaccess.entity.IntegrationContributionOutboxEntity;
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
                .filter(entity -> entity.sagaId().equals(sagaId))
                .map(mapper::toSaga).findFirst();
    }

    @Override
    public void saveContributionSaga(final ContributionSaga saga) {
        final MemoryOutbox<IntegrationContributionOutboxEntity> outbox = transaction.writableState().contributions();
        outbox.findAll().stream()
                .filter(entity -> entity.type().equals(IntegrationContributionOutboxMessage.INTEGRATION_SAGA_NAME))
                .filter(entity -> entity.sagaId().equals(saga.sagaId()))
                .forEach(entity -> outbox.replaceMessage(entity.messageId(),
                        mapper.toEntity(mapper.toDomain(entity).withSaga(saga))));
    }

    @Override
    public void saveContributionRequest(final IntegrationContributionOutboxMessage message) {
        transaction.writableState().contributions().queue(message.messageId(), mapper.toEntity(message));
    }

    @Override
    public List<IntegrationContributionOutboxMessage> findContributionRequestsByStatus(final OutboxStatus status) {
        return transaction.state().contributions().findByStatus(status).stream()
                .filter(message -> message.type().equals(IntegrationContributionOutboxMessage.INTEGRATION_SAGA_NAME))
                .map(mapper::toDomain).toList();
    }

    @Override
    public void updateContributionRequestStatus(final UUID messageId, final OutboxStatus status) {
        transaction.writableState().contributions().updateStatus(messageId, status);
    }
}
