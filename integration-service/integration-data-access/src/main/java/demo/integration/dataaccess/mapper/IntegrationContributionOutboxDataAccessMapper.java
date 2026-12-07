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
        return IntegrationContributionOutboxMessage.builder()
                .messageId(snapshot.messageId())
                .saga(snapshot.saga())
                .type(snapshot.type())
                .payload(snapshot.payload())
                .build();
    }

    @Builder
    public record Snapshot(UUID messageId, ContributionSaga saga, String type, IntegrationContributionOutboxMessage.Payload payload) {}
}
