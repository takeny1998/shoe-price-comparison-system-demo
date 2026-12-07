package demo.integration.application.outbox.model.observation;

import demo.common.domain.valueobject.IntegrationId;
import demo.saga.SagaStatus;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.util.UUID;

public record ApprovalSaga(UUID sagaId, UUID flowId, IntegrationId integrationId, UUID contributionId,
                    SagaStatus status, IntegrationStatus integrationStatus) {}
