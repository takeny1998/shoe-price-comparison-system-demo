package demo.product.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import demo.product.application.outbox.model.ProductOutboxMessage.ProfitResponse;
import java.util.Optional;
import java.util.UUID;

public interface MemberOutboxRepository {
    Optional<ProductOutboxMessage<?>> findProfitResponse(UUID sagaId);

    void saveProfitResponse(ProductOutboxMessage<ProfitResponse> transmission);

    void queue(ProductOutboxMessage<?> transmission);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
