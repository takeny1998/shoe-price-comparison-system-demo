package demo.integration.application.outbox.model.observation;

import demo.common.domain.valueobject.ReplacementId;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.saga.SagaStatus;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ApprovalSaga(UUID sagaId, UUID flowId, ReplacementId integrationId, UUID contributionId,
                    SagaStatus status, IntegrationStatus integrationStatus) {}
