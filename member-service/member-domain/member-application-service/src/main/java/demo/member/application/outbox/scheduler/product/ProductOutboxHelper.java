package demo.member.application.outbox.scheduler.product;

import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.member.application.outbox.model.product.ProductEventPayload;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.ProductOutboxRepository;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class ProductOutboxHelper {
    private final ProductOutboxRepository repository;

    @Transactional(readOnly = true)
    public List<ProductOutboxMessage> findByOutboxStatus(final OutboxStatus status) {
        return repository.findCalculationsByOutboxStatus(status);
    }

    @Transactional
    public void updateOutboxMessage(final ProductOutboxMessage message, final OutboxStatus status) {
        repository.updateCalculationStatus(message.messageId(), status);
    }

    @Transactional(readOnly = true)
    public boolean hasStarted(final CreationRequest candidate) {
        return repository.hasStarted(candidate);
    }

    @Transactional
    public void saveRequestOutboxMessage(final ProductEventPayload payload) {
        repository.start(new ProductOutboxMessage(UUID.randomUUID(), UUID.randomUUID(), payload, SagaStatus.STARTED));
    }

    @Transactional(readOnly = true)
    public Optional<ProductOutboxMessage> findStarted(final UUID sagaId) {
        return repository.findBySagaIdAndSagaStatus(sagaId, SagaStatus.STARTED);
    }

    @Transactional
    public void updateSagaStatus(final ProductOutboxMessage calculation, final SagaStatus status) {
        repository.saveSaga(new ProductOutboxMessage(calculation.messageId(), calculation.sagaId(), calculation.payload(), status));
    }
}
