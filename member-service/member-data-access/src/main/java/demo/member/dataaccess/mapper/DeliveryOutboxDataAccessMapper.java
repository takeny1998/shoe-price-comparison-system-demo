package demo.member.dataaccess.mapper;

import demo.member.application.outbox.model.delivery.DeliveryOutboxMessage;
import demo.member.application.outbox.model.delivery.DiscordDeliveryPayload;
import java.util.UUID;
import lombok.Builder;

public final class DeliveryOutboxDataAccessMapper {
    public Snapshot toSnapshot(final DeliveryOutboxMessage message) {
        return Snapshot.builder()
                .type(message.type())
                .messageId(message.messageId())
                .payload(message.payload())
                .build();
    }

    public DeliveryOutboxMessage toDomain(final Snapshot snapshot) {
        return DeliveryOutboxMessage.builder()
                .messageId(snapshot.messageId())
                .payload(snapshot.payload())
                .build();
    }

    @Builder
    public record Snapshot(String type, UUID messageId, DiscordDeliveryPayload payload) {}
}
