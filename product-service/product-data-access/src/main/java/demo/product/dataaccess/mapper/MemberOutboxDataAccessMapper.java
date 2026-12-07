package demo.product.dataaccess.mapper;

import demo.product.application.outbox.model.member.MemberOutboxMessage;
import java.util.UUID;

public final class MemberOutboxDataAccessMapper {
    public Snapshot toSnapshot(final MemberOutboxMessage message) {
        return new Snapshot(message.messageId(), message.flowId(), message.sagaId(), message.type(), message.payload());
    }

    public MemberOutboxMessage toDomain(final Snapshot snapshot) {
        return new MemberOutboxMessage(snapshot.messageId(), snapshot.flowId(), snapshot.sagaId(), snapshot.type(), snapshot.payload());
    }

    public record Snapshot(UUID messageId, UUID flowId, UUID sagaId, String type, MemberOutboxMessage.ProfitResponse payload) {}
}
