package demo.integration.application.outbox.model.observation;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.CollectionId;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import lombok.Builder;

@Builder
public record IntegrationCreatedPayload(ReplacementId integrationId, CollectionId observationId,
                                 long revision, IntegrationStatus status, Instant createdAt) implements ObservationOutboxMessage.Payload {}
