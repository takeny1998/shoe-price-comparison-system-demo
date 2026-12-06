package demo.integration.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import demo.integration.messaging.mapper.IntegrationMessagingDataMapper;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationRequestMemoryListener {
    private final IntegrationMessageListener listener;
    private final IntegrationMessagingDataMapper mapper = new IntegrationMessagingDataMapper();

    public void receive(final MessageEnvelope<ProductMessages.IntegrationCreation> message) {
        listener.createIntegration(mapper.toCreationRequest(message));
    }
}
