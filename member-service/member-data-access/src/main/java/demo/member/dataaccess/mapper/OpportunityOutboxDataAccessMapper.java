package demo.member.dataaccess.mapper;

import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.application.outbox.model.opportunity.OpportunityPayload;
import java.util.UUID;
import lombok.Builder;

public final class OpportunityOutboxDataAccessMapper {
    public Snapshot toSnapshot(final OpportunityOutboxMessage message) {
        return Snapshot.builder()
                .type(message.type())
                .messageId(message.messageId())
                .flowId(message.flowId())
                .sagaId(message.sagaId())
                .payload(message.payload())
                .build();
    }

    public OpportunityOutboxMessage toDomain(final Snapshot snapshot) {
        return OpportunityOutboxMessage.builder()
                .messageId(snapshot.messageId())
                .flowId(snapshot.flowId())
                .sagaId(snapshot.sagaId())
                .payload(snapshot.payload())
                .build();
    }

    @Builder
    public record Snapshot(String type, UUID messageId, UUID flowId, UUID sagaId, OpportunityPayload payload) {}
}
