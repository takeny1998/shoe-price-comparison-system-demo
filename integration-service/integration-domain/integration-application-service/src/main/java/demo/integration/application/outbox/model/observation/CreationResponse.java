package demo.integration.application.outbox.model.observation;

import java.util.UUID;

public record CreationResponse(UUID messageId, UUID flowId, IntegrationCreatedPayload payload) {}
