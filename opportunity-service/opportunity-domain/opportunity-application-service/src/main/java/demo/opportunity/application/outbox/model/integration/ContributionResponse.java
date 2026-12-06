package demo.opportunity.application.outbox.model.integration;

import java.util.UUID;

public record ContributionResponse(UUID messageId, UUID flowId, UUID sagaId, ContributionEventPayload payload) {}
