package demo.collection.application.outbox.model.replacement;

import demo.outbox.OutboxStatus;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record ReplacementOutboxMessage(UUID messageId, UUID flowId, @Nullable UUID sagaId, Instant createdAt,
                                       String type, String payload, OutboxStatus outboxStatus) {
    public static final String REQUEST = "REPLACEMENT_REQUEST";
    public static final String APPROVAL_RESPONSE = "REPLACEMENT_APPROVAL_RESPONSE";
    public static final String CANCELLATION_RESPONSE = "REPLACEMENT_CANCELLATION_RESPONSE";
}
