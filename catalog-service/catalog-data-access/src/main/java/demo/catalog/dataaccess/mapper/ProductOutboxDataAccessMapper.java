package demo.catalog.dataaccess.mapper;

import demo.catalog.application.outbox.model.product.InterpretationPayload;
import demo.catalog.application.outbox.model.product.ProductOutboxMessage;
import java.util.UUID;
import lombok.Builder;

public final class ProductOutboxDataAccessMapper {
    public Snapshot toSnapshot(final ProductOutboxMessage message) {
        return Snapshot.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public ProductOutboxMessage toDomain(final Snapshot snapshot) {
        return ProductOutboxMessage.builder()
                .messageId(snapshot.messageId())
                .flowId(snapshot.flowId())
                .type(snapshot.type())
                .payload(snapshot.payload())
                .build();
    }

    @Builder
    public record Snapshot(UUID messageId, UUID flowId, String type, InterpretationPayload payload) {}
}
