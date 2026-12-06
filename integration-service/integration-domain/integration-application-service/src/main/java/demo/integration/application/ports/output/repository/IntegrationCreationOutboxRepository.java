package demo.integration.application.ports.output.repository;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationCreationOutboxRepository {
    void saveCreationResponse(CreationResponse response);

    Optional<CreationResponse> findCreationResponse(UUID flowId);

    void queueCreationResponse(CreationResponse response);

    List<CreationResponse> pendingCreationResponses();

    void markCreationResponsePublished(UUID messageId);

    record CreationResponse(UUID messageId, UUID flowId, IntegrationId integrationId, ObservationId observationId,
                            long revision, IntegrationStatus status, Instant createdAt) {}
}
