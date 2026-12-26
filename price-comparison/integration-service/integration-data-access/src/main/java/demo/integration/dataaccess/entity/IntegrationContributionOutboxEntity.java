package demo.integration.dataaccess.entity;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.outbox.model.contribution.IntegrationContributionOutboxMessage;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.saga.SagaStatus;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record IntegrationContributionOutboxEntity(
        UUID messageId,
        UUID sagaId,
        UUID flowId,
        IntegrationId integrationId,
        Optional<UUID> contributionId,
        SagaStatus sagaStatus,
        IntegrationStatus integrationStatus,
        String type,
        IntegrationContributionOutboxMessage.Payload payload) {}
