package demo.integration.application.outbox.model.contribution;

import demo.common.domain.valueobject.IntegrationId;
import demo.saga.SagaStatus;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.util.Optional;
import java.util.UUID;

public record ContributionSaga(UUID sagaId, UUID flowId, IntegrationId integrationId,
                        Optional<UUID> contributionId, SagaStatus status, IntegrationStatus integrationStatus) {}
