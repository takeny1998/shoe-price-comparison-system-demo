package demo.integration.dataaccess.entity;

import demo.common.domain.valueobject.ReplacementId;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.saga.SagaStatus;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ApprovalSagaEmbeddable(
        UUID sagaId,
        UUID flowId,
        ReplacementId integrationId,
        UUID contributionId,
        SagaStatus status,
        IntegrationStatus integrationStatus) {}
