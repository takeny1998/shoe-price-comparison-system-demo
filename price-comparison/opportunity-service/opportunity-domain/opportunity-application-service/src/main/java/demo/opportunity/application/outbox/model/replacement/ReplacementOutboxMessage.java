package demo.opportunity.application.outbox.model.replacement;

import demo.outbox.OutboxStatus;
import java.time.Instant;
import java.util.UUID;

public record ReplacementOutboxMessage(UUID messageId, UUID flowId, UUID sagaId, Instant createdAt,
                                       String type, String payload, OutboxStatus outboxStatus) {
    public static final String UPDATE_RESPONSE = "UPDATE_RESPONSE";
    public static final String CANCELLATION_RESPONSE = "UPDATE_CANCELLATION_RESPONSE";
}
