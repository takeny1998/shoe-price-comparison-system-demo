package demo.integration.messaging.mapper;

import demo.integration.application.ports.output.repository.ObservationOutboxRepository.CreationResponse;
import demo.integration.messaging.message.CreationResponseMessage;

public final class IntegrationCreateResponseMessagingDataMapper {
    public CreationResponseMessage toCreationResponseMessage(final CreationResponse response) {
        return new CreationResponseMessage(response.messageId(), response.flowId(), response.integrationId().value(),
                    response.observationId().value(), response.revision(), response.status().name(), response.createdAt());
    }
}
