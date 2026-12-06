package demo.integration.application.outbox.model.observation;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.saga.SagaStatus;
import java.util.UUID;

public record ApprovalSaga(UUID sagaId, UUID flowId, IntegrationId integrationId, UUID contributionId,
                    SagaStatus status) {}
