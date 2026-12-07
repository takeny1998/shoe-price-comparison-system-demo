package demo.opportunity.dataaccess.mapper;

import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.opportunity.application.outbox.model.integration.ContributionEventPayload;
import java.util.UUID;

public final class IntegrationOutboxDataAccessMapper {
    public Snapshot toSnapshot(final IntegrationOutboxMessage message) {
        return new Snapshot(message.messageId(), message.flowId(), message.sagaId(), message.type(), message.payload());
    }

    public IntegrationOutboxMessage toDomain(final Snapshot snapshot) {
        return new IntegrationOutboxMessage(snapshot.messageId(), snapshot.flowId(), snapshot.sagaId(), snapshot.type(), snapshot.payload());
    }

    public record Snapshot(UUID messageId, UUID flowId, UUID sagaId, String type, ContributionEventPayload payload) {}
}
