package demo.integration.application.ports.output;

import demo.common.domain.IntegrationId;
import demo.common.domain.ObservationId;
import demo.integration.application.ports.output.IntegrationWorkflowStore.ContributionSaga;
import demo.integration.application.ports.output.IntegrationWorkflowStore.Transmission;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationCreationOutbox {
    void commitCreation(Integration integration, ContributionSaga saga, Transmission contribution, CreationResponse response);

    Optional<CreationResponse> findCreationResponse(UUID flowId);

    void queueCreationResponse(CreationResponse response);

    List<CreationResponse> pendingCreationResponses();

    void markCreationResponsePublished(UUID messageId);

    record CreationResponse(UUID messageId, UUID flowId, IntegrationId integrationId, ObservationId observationId,
                            long revision, IntegrationStatus status, Instant createdAt) {}
}
