package demo.product.dataaccess.mapper;

import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import java.util.Optional;
import java.util.UUID;

public final class IntegrationOutboxDataAccessMapper {
    public Snapshot toSnapshot(final IntegrationOutboxMessage<?> message) {
        return new Snapshot(message.messageId(), message.flowId(), message.sagaId(), message.type(), message.payload());
    }

    public IntegrationOutboxMessage<?> toDomain(final Snapshot snapshot) {
        return new IntegrationOutboxMessage<>(snapshot.messageId(), snapshot.flowId(), snapshot.sagaId(), snapshot.type(), snapshot.payload());
    }

    public record Snapshot(UUID messageId, UUID flowId, Optional<UUID> sagaId, IntegrationOutboxMessage.Type type,
                           IntegrationOutboxMessage.Payload payload) {}
}
