package demo.opportunity.dataaccess.entity;

import demo.opportunity.application.outbox.model.integration.ContributionEventPayload;
import java.util.UUID;
import lombok.Builder;

@Builder
public record IntegrationOutboxEntity(
        UUID messageId,
        UUID flowId,
        UUID sagaId,
        String type,
        ContributionEventPayload payload) {}
