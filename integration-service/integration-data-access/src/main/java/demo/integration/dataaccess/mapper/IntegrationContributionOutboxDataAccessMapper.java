package demo.integration.dataaccess.mapper;

import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.application.outbox.model.contribution.ContributionSaga;
import java.util.UUID;
import lombok.Builder;

public final class IntegrationContributionOutboxDataAccessMapper {
    public Snapshot toSnapshot(final IntegrationContributionOutboxMessage message) {
        return Snapshot.builder()
                .messageId(message.messageId())
                .saga(message.saga())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public IntegrationContributionOutboxMessage toDomain(final Snapshot snapshot) {
        return new IntegrationContributionOutboxMessage(snapshot.messageId(), snapshot.saga(), snapshot.type(), snapshot.payload());
    }

    @Builder
    public record Snapshot(UUID messageId, ContributionSaga saga, String type, IntegrationContributionOutboxMessage.Payload payload) {}
}
