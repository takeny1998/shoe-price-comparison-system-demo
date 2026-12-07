package demo.integration.messaging.message;

import java.time.Instant;
import java.util.UUID;
import lombok.Builder;

@Builder
public record CreationResponseMessage(UUID messageId, UUID flowId, UUID integrationId, UUID observationId,
                                      long revision, String status, Instant createdAt) {}
