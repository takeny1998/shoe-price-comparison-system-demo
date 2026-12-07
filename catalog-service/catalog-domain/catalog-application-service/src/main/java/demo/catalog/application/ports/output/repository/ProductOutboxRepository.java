package demo.catalog.application.ports.output.repository;

import demo.catalog.application.outbox.model.product.ProductOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.UUID;

public interface ProductOutboxRepository {
    void saveInterpretation(ProductOutboxMessage request);

    List<ProductOutboxMessage> findByTypeAndStatus(String type, OutboxStatus status);

    void updateInterpretationStatus(UUID messageId, OutboxStatus status);
}
