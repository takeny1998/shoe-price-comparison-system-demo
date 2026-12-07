package demo.integration.dataaccess.adapter;

import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Type;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.integration.dataaccess.mapper.ObservationOutboxDataAccessMapper;
import demo.outbox.OutboxStatus;
import demo.outbox.memory.MemoryOutbox;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ObservationOutboxRepositoryImpl implements ObservationOutboxRepository {
    private final IntegrationMemoryTransaction transaction;
    private final ObservationOutboxDataAccessMapper mapper = new ObservationOutboxDataAccessMapper();

    @Override
    public Optional<ApprovalSaga> findApprovalSaga(final UUID sagaId) {
        synchronized (transaction) {
            return transaction.state().observations().findAll().stream()
                    .filter(message -> message.type() == Type.INTEGRATION_SAGA_NAME)
                    .flatMap(message -> message.saga().stream())
                    .filter(saga -> saga.sagaId().equals(sagaId)).findFirst();
        }
    }

    @Override
    public void saveApprovalSaga(final ApprovalSaga saga) {
        synchronized (transaction) {
            final MemoryOutbox<ObservationOutboxDataAccessMapper.Snapshot> outbox = transaction.state().observations();
            outbox.findAll().stream()
                    .filter(message -> message.type() == Type.INTEGRATION_SAGA_NAME)
                    .filter(message -> message.saga().filter(previous -> previous.sagaId().equals(saga.sagaId())).isPresent())
                    .forEach(snapshot -> outbox.replaceMessage(snapshot.messageId(),
                            mapper.toSnapshot(mapper.toDomain(snapshot).withSaga(saga))));
        }
    }

    @Override
    public void saveObservationMessage(final ObservationOutboxMessage<?> message) {
        synchronized (transaction) {
            transaction.state().observations().queue(message.messageId(), mapper.toSnapshot(message));
        }
    }

    @Override
    public Optional<ObservationOutboxMessage<?>> findByTypeAndFlowId(final Type type, final UUID flowId) {
        synchronized (transaction) {
            return transaction.state().observations().findAll().stream()
                    .filter(message -> message.type() == type && message.flowId().equals(flowId))
                    .map(mapper::toDomain).findFirst();
        }
    }

    @Override
    public List<ObservationOutboxMessage<?>> findByTypeAndStatus(final Type type, final OutboxStatus status) {
        synchronized (transaction) {
            return transaction.state().observations().findByStatus(status).stream()
                    .filter(message -> message.type() == type)
                    .map(mapper::toDomain).toList();
        }
    }

    @Override
    public void updateObservationMessageStatus(final UUID messageId, final OutboxStatus status) {
        synchronized (transaction) {
            transaction.state().observations().updateStatus(messageId, status);
        }
    }
}
