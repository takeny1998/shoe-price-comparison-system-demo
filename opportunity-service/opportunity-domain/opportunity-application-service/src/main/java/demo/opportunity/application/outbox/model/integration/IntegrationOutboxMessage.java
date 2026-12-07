package demo.opportunity.application.outbox.model.integration;

import java.util.UUID;
import lombok.Builder;

@Builder
public record IntegrationOutboxMessage(UUID messageId, UUID flowId, UUID sagaId, String type, ContributionEventPayload payload) {
    public static final String INTEGRATION_SAGA_NAME = "IntegrationPublicationSaga";
}
