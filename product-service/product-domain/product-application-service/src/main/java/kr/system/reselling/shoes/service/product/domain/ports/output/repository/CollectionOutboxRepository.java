package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.collection.CollectionOutboxMessage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionOutboxRepository {

    @NonNull CollectionOutboxMessage save(@NonNull CollectionOutboxMessage message);

    Optional<List<CollectionOutboxMessage>> findByTypeAndOutboxStatus(@NonNull String type, @NonNull OutboxStatus outboxStatus);

    @NonNull Optional<CollectionOutboxMessage> findByTypeAndFlowIdAndOutboxStatus(@NonNull String type, @NonNull UUID flowId, @NonNull OutboxStatus outboxStatus);

    void deleteByTypeAndOutboxStatus(@NonNull String type, @NonNull OutboxStatus outboxStatus);
}
