package demo.product.application.outbox.scheduler.integration;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.ApprovalResponse;
import demo.product.application.outbox.model.ProductOutboxMessage.IntegrationRequest;
import demo.product.application.ports.output.repository.IntegrationOutboxRepository;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationOutboxHelper {
    private final IntegrationOutboxRepository repository;

    public void updateOutboxMessage(final ProductOutboxMessage<?> message, final OutboxStatus status) {
        repository.updateOutboxStatus(message.messageId(), status);
    }

    public void saveRequestOutboxMessage(final IntegrationRequest payload) {
        repository.saveIntegrationRequest(new ProductOutboxMessage<>(UUID.randomUUID(), payload.flowId(), Optional.empty(), payload));
    }

    public void saveResponseOutboxMessage(final ApprovalResponse payload) {
        repository.saveApprovalResponse(new ProductOutboxMessage<>(UUID.randomUUID(), payload.flowId(), Optional.of(payload.sagaId()), payload));
    }

    public boolean replayApprovalResponse(final UUID sagaId, final boolean cancellation) {
        final Optional<ProductOutboxMessage<?>> response = repository.findApprovalResponse(sagaId, cancellation);
        response.ifPresent(repository::queue);
        return response.isPresent();
    }
}
