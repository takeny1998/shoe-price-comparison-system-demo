package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.catalog.CatalogOutboxMessage;

import java.util.List;
import java.util.Optional;

public interface CatalogOutboxRepository {

    void saveAll(@NonNull List<CatalogOutboxMessage> messages);

    Optional<List<CatalogOutboxMessage>> findAllByStatus(@NonNull OutboxStatus status);

    CatalogOutboxMessage save(@NonNull CatalogOutboxMessage message);

    void deleteByStatus(@NonNull OutboxStatus status);
}
