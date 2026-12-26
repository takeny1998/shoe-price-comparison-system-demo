package demo.collection.application.ports.output.repository;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReplacementOutboxRepository {
    void save(ReplacementOutboxMessage message);

    Optional<ReplacementOutboxMessage> findApprovalResponse(UUID sagaId, boolean cancellation);

    void queue(ReplacementOutboxMessage message);

    List<ReplacementOutboxMessage> findByTypeAndStatus(String type, OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
