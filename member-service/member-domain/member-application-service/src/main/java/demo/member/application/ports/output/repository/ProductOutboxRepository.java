package demo.member.application.ports.output.repository;

import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.outbox.OutboxStatus;
import demo.saga.SagaStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductOutboxRepository {
    boolean hasStarted(CreationRequest request);

    void start(ProductOutboxMessage request);

    Optional<ProductOutboxMessage> findBySagaIdAndSagaStatus(UUID sagaId, SagaStatus status);

    void saveSaga(ProductOutboxMessage calculation);

    List<ProductOutboxMessage> findCalculationsByOutboxStatus(OutboxStatus status);

    void updateCalculationStatus(UUID messageId, OutboxStatus status);
}
