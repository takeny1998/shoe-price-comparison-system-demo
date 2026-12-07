package demo.product.application.outbox.scheduler.integration;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.IntegrationRequest;
import demo.product.application.ports.output.repository.IntegrationOutboxRepository;
import java.util.List;
import java.util.Optional;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.Type;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class IntegrationOutboxHelper {
    private final IntegrationOutboxRepository repository;

    @Transactional
    public void updateOutboxMessage(final IntegrationOutboxMessage<?> message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }

    @Transactional
    public void saveRequestOutboxMessage(final IntegrationRequest payload) {
        repository.saveIntegrationRequest(new IntegrationOutboxMessage<>(UUID.randomUUID(), payload.flowId(), Optional.empty(), Type.OBSERVATION_FLOW_NAME, payload));
    }

    @Transactional
    public void saveResponseOutboxMessage(final ApprovalResponse payload) {
        repository.saveApprovalResponse(new IntegrationOutboxMessage<>(UUID.randomUUID(), payload.flowId(), Optional.of(payload.sagaId()), Type.INTEGRATION_SAGA_NAME, payload));
    }

    @Transactional(readOnly = true)
    public List<IntegrationOutboxMessage<?>> findByTypeAndStatus(final Type type, final OutboxStatus status) {
        return repository.findByTypeAndStatus(type, status);
    }

    @Transactional
    public boolean replayApprovalResponse(final UUID sagaId, final boolean cancellation) {
        final Optional<IntegrationOutboxMessage<?>> response = repository.findApprovalResponse(sagaId, cancellation);
        response.ifPresent(repository::queue);
        return response.isPresent();
    }
}
