package demo.integration.messaging.mapper;

import demo.integration.application.outbox.model.observation.CreationResponse;
import demo.integration.messaging.message.CreationResponseMessage;

public final class IntegrationCreateResponseMessagingDataMapper {
    public CreationResponseMessage toCreationResponseMessage(final CreationResponse response) {
        return new CreationResponseMessage(response.messageId(), response.flowId(), response.payload().integrationId().value(),
                    response.payload().observationId().value(), response.payload().revision(), response.payload().status().name(), response.payload().createdAt());
    }
}
