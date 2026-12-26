package demo.collection.application.ports.output.repository;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ProductReplacementEventPayload;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReplacementOutboxRepository {
    void saveReplacementRequest(ReplacementOutboxMessage<ProductReplacementEventPayload> transmission);

    Optional<ReplacementOutboxMessage<?>> findApprovalResponse(UUID sagaId, boolean cancellation);

    void saveApprovalResponse(ReplacementOutboxMessage<ApprovalResponse> transmission);

    void queue(ReplacementOutboxMessage<?> transmission);

    List<ReplacementOutboxMessage<?>> findByTypeAndStatus(ReplacementOutboxMessage.Type type, OutboxStatus status);

    void updateOutboxStatus(UUID messageId, OutboxStatus status);
}
