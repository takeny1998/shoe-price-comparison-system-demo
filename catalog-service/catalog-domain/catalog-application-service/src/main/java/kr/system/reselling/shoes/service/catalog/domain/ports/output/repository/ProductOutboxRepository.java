package kr.system.reselling.shoes.service.catalog.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.catalog.domain.outbox.model.product.ProductOutboxMessage;

import java.util.List;
import java.util.Optional;

public interface ProductOutboxRepository {

    void saveAll(@NonNull List<ProductOutboxMessage> messages);

    @NonNull Optional<List<ProductOutboxMessage>> findAllByTypeAndStatus(@NonNull String type, @NonNull OutboxStatus status);

    @NonNull ProductOutboxMessage save(@NonNull ProductOutboxMessage message);

    void deleteByTypeAndStatus(@NonNull String type, @NonNull OutboxStatus status);
}
