package demo.catalog.dataaccess.mapper;

import demo.catalog.application.outbox.model.product.InterpretationPayload;
import demo.catalog.application.outbox.model.product.ProductOutboxMessage;
import java.util.UUID;

public final class ProductOutboxDataAccessMapper {
    public Snapshot toSnapshot(final ProductOutboxMessage message) {
        return new Snapshot(message.messageId(), message.flowId(), message.type(), message.payload());
    }

    public ProductOutboxMessage toDomain(final Snapshot snapshot) {
        return new ProductOutboxMessage(snapshot.messageId(), snapshot.flowId(), snapshot.type(), snapshot.payload());
    }

    public record Snapshot(UUID messageId, UUID flowId, String type, InterpretationPayload payload) {}
}
