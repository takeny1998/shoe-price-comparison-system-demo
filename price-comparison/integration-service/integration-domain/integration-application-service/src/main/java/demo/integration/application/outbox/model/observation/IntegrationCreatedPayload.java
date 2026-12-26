package demo.integration.application.outbox.model.observation;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import lombok.Builder;

@Builder
public record IntegrationCreatedPayload(IntegrationId integrationId, ObservationId observationId,
                                 long revision, IntegrationStatus status, Instant createdAt) implements ObservationOutboxMessage.Payload {}
