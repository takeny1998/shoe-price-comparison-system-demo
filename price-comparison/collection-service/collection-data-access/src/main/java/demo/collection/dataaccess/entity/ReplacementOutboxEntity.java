package demo.collection.dataaccess.entity;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ReplacementOutboxEntity(UUID messageId, UUID flowId, Optional<UUID> sagaId, Instant createdAt,
                                      ReplacementOutboxMessage.Type type, ReplacementOutboxMessage.Payload payload) {}
