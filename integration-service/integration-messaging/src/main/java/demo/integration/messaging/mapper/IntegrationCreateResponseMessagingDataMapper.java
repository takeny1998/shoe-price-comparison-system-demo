package demo.integration.messaging.mapper;

import demo.integration.application.outbox.model.observation.CreationResponse;
import demo.integration.messaging.message.CreationResponseMessage;

public final class IntegrationCreateResponseMessagingDataMapper {
    public CreationResponseMessage toCreationResponseMessage(final CreationResponse response) {
        return CreationResponseMessage.builder()
                .messageId(response.messageId())
                .flowId(response.flowId())
                .integrationId(response.payload().integrationId().value())
                .observationId(response.payload().observationId().value())
                .revision(response.payload().revision())
                .status(response.payload().status().name())
                .createdAt(response.payload().createdAt())
                .build();
    }
}
