package demo.collection.application.outbox.model.replacement;

import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ReplacementOutboxMessage<P extends ReplacementOutboxMessage.Payload>(
        UUID messageId, UUID flowId, Optional<UUID> sagaId, Instant createdAt, Type type, P payload) {
    public enum Type { COLLECTION_FLOW_NAME, REPLACEMENT_SAGA_NAME }

    public <T extends Payload> ReplacementOutboxMessage<T> withPayload(final Class<T> payloadType) {
        return new ReplacementOutboxMessage<>(messageId, flowId, sagaId, createdAt, type, payloadType.cast(payload));
    }

    public sealed interface Payload permits ProductReplacementEventPayload, ApprovalResponse {}

    @Builder
    public record ProductReplacementEventPayload(UUID productId, UUID collectionId, UUID itemId,
                                                 String marketCode, TradeType tradeType, BigDecimal price,
                                                 long revision, Instant collectedAt, Instant validUntil) implements Payload {}

    @Builder
    public record ApprovalResponse(UUID flowId, UUID sagaId, ReplacementId replacementId,
                                   ReplacementApprovalStatus status, boolean cancellation,
                                   List<String> failures) implements Payload {
        public ApprovalResponse {
            failures = List.copyOf(failures);
        }
    }
}
