package demo.product.dataaccess.mapper;

import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

public final class IntegrationOutboxDataAccessMapper {
    public Snapshot toSnapshot(final IntegrationOutboxMessage<?> message) {
        return Snapshot.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public IntegrationOutboxMessage<?> toDomain(final Snapshot snapshot) {
        return IntegrationOutboxMessage.<IntegrationOutboxMessage.Payload>builder()
                .messageId(snapshot.messageId())
                .flowId(snapshot.flowId())
                .sagaId(snapshot.sagaId())
                .type(snapshot.type())
                .payload(snapshot.payload())
                .build();
    }

    @Builder
    public record Snapshot(UUID messageId, UUID flowId, Optional<UUID> sagaId, IntegrationOutboxMessage.Type type,
                           IntegrationOutboxMessage.Payload payload) {}
}
