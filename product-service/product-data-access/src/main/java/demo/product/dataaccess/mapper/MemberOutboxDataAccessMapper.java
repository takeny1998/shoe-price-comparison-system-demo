package demo.product.dataaccess.mapper;

import demo.product.application.outbox.model.member.MemberOutboxMessage;
import java.util.UUID;
import lombok.Builder;

public final class MemberOutboxDataAccessMapper {
    public Snapshot toSnapshot(final MemberOutboxMessage message) {
        return Snapshot.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public MemberOutboxMessage toDomain(final Snapshot snapshot) {
        return MemberOutboxMessage.builder()
                .messageId(snapshot.messageId())
                .flowId(snapshot.flowId())
                .sagaId(snapshot.sagaId())
                .type(snapshot.type())
                .payload(snapshot.payload())
                .build();
    }

    @Builder
    public record Snapshot(UUID messageId, UUID flowId, UUID sagaId, String type, MemberOutboxMessage.ProfitResponse payload) {}
}
