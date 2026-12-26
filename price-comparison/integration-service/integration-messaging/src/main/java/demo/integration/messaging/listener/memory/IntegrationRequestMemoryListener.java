package demo.integration.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.CollectionMessages;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import demo.integration.messaging.mapper.IntegrationMessagingDataMapper;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationRequestMemoryListener {
    private final IntegrationMessageListener listener;
    private final IntegrationMessagingDataMapper mapper;

    public void receive(final MessageEnvelope<CollectionMessages.ReplacementRequest> message) {
        listener.createIntegration(mapper.toCreationRequest(message));
    }
}
