package demo.member.application.outbox.scheduler.product;

import demo.member.application.outbox.model.product.CalculationRequest;
import demo.member.application.outbox.model.product.ProductEventPayload;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductOutboxHelper {
    private final ProductOutboxRepository repository;

    public List<CalculationRequest> findByOutboxStatus(final OutboxStatus status) {
        return repository.findCalculationsByOutboxStatus(status);
    }

    public void updateOutboxMessage(final CalculationRequest message, final OutboxStatus status) {
        repository.updateCalculationStatus(message.messageId(), status);
    }

    public boolean hasStarted(final CreationRequest candidate) {
        return repository.hasStarted(candidate);
    }

    public void saveRequestOutboxMessage(final ProductEventPayload payload) {
        repository.start(new CalculationRequest(UUID.randomUUID(), UUID.randomUUID(), payload));
    }

    public Optional<CalculationRequest> findStarted(final UUID sagaId) {
        return repository.findStarted(sagaId);
    }

    public void markCompleted(final UUID sagaId) {
        repository.markCompleted(sagaId);
    }
}
