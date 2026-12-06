package demo.product.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.ProductOutboxMessage;
import java.util.List;

public interface ProductOutboxDispatchRepository {
    List<ProductOutboxMessage<?>> findByOutboxStatus(OutboxStatus status);
}
