package demo.member.dataaccess.mapper;

import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.member.application.outbox.model.product.ProductEventPayload;
import demo.saga.SagaStatus;
import java.util.UUID;
import lombok.Builder;

public final class ProductOutboxDataAccessMapper {
    public Snapshot toSnapshot(final ProductOutboxMessage message) {
        return Snapshot.builder()
                .type(message.type())
                .messageId(message.messageId())
                .sagaId(message.sagaId())
                .payload(message.payload())
                .sagaStatus(message.sagaStatus())
                .build();
    }

    public ProductOutboxMessage toDomain(final Snapshot snapshot) {
        return ProductOutboxMessage.builder()
                .messageId(snapshot.messageId())
                .sagaId(snapshot.sagaId())
                .payload(snapshot.payload())
                .sagaStatus(snapshot.sagaStatus())
                .build();
    }

    @Builder
    public record Snapshot(String type, UUID messageId, UUID sagaId, ProductEventPayload payload, SagaStatus sagaStatus) {}
}
