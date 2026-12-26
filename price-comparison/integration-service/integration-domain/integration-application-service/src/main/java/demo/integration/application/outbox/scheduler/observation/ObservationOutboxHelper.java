package demo.integration.application.outbox.scheduler.observation;

import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Approval;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Release;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Type;
import demo.integration.application.outbox.model.observation.IntegrationCreatedPayload;
import demo.integration.application.ports.output.repository.ObservationOutboxRepository;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ObservationOutboxHelper {
    private final ObservationOutboxRepository repository;

    @Transactional(readOnly = true)
    public List<ObservationOutboxMessage<?>> findReady(final Type type) {
        return repository.findByTypeAndStatus(type, OutboxStatus.STARTED).stream()
                .filter(message -> type != Type.INTEGRATION_SAGA_NAME
                        || message.saga().filter(saga -> saga.status() == SagaStatus.PROCESSING).isPresent())
                .toList();
    }

    @Transactional
    public void updateOutboxMessage(final ObservationOutboxMessage<?> message, final OutboxStatus status) {
        repository.updateObservationMessageStatus(message.messageId(), status);
    }

    @Transactional
    public void saveApprovalRequest(final ApprovalSaga saga, final Approval payload) {
        repository.saveObservationMessage(new ObservationOutboxMessage<>(UUID.randomUUID(), saga.flowId(),
                Type.INTEGRATION_SAGA_NAME, Optional.of(saga), payload));
    }

    @Transactional
    public void saveReleaseRequest(final ApprovalSaga saga) {
        repository.saveObservationMessage(new ObservationOutboxMessage<>(UUID.randomUUID(), saga.flowId(),
                Type.PROFIT_RELEASE_FLOW_NAME, Optional.of(saga), new Release(saga.integrationId())));
    }

    @Transactional(readOnly = true)
    public Optional<ApprovalSaga> findApprovalSaga(final UUID sagaId) {
        return repository.findApprovalSaga(sagaId);
    }

    @Transactional
    public void saveApprovalSaga(final ApprovalSaga saga) {
        repository.saveApprovalSaga(saga);
    }

    @Transactional
    public void saveCreationResponse(final UUID flowId, final IntegrationCreatedPayload payload) {
        repository.saveObservationMessage(new ObservationOutboxMessage<>(UUID.randomUUID(), flowId,
                Type.OBSERVATION_FLOW_NAME, Optional.empty(), payload));
    }

    @Transactional
    public boolean replayCreationResponse(final UUID flowId) {
        final Optional<ObservationOutboxMessage<?>> response = repository.findByTypeAndFlowId(Type.OBSERVATION_FLOW_NAME, flowId);
        response.ifPresent(repository::saveObservationMessage);
        return response.isPresent();
    }
}
