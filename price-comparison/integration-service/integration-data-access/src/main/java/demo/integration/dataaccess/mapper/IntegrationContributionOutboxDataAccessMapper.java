package demo.integration.dataaccess.mapper;

import demo.integration.application.outbox.model.contribution.ContributionSaga;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.dataaccess.entity.IntegrationContributionOutboxEntity;

public final class IntegrationContributionOutboxDataAccessMapper {
    public IntegrationContributionOutboxEntity toEntity(final IntegrationContributionOutboxMessage message) {
        final ContributionSaga saga = message.saga();
        return IntegrationContributionOutboxEntity.builder()
                .messageId(message.messageId())
                .sagaId(saga.sagaId())
                .flowId(saga.flowId())
                .integrationId(saga.integrationId())
                .contributionId(saga.contributionId())
                .sagaStatus(saga.status())
                .integrationStatus(saga.integrationStatus())
                .type(message.type())
                .payload(message.payload())
                .build();
    }

    public IntegrationContributionOutboxMessage toDomain(final IntegrationContributionOutboxEntity entity) {
        return IntegrationContributionOutboxMessage.builder()
                .messageId(entity.messageId())
                .saga(toSaga(entity))
                .type(entity.type())
                .payload(entity.payload())
                .build();
    }

    public ContributionSaga toSaga(final IntegrationContributionOutboxEntity entity) {
        return ContributionSaga.builder()
                .sagaId(entity.sagaId())
                .flowId(entity.flowId())
                .integrationId(entity.integrationId())
                .contributionId(entity.contributionId())
                .status(entity.sagaStatus())
                .integrationStatus(entity.integrationStatus())
                .build();
    }
}
