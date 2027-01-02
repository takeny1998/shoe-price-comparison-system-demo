package demo.replacement.messaging.listener.memory;

import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MessageEnvelope;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public final class ReplacementRequestMemoryListener {
    private final ReplacementMessageListener listener;

    private final ReplacementMessagingDataMapper mapper;

    public void receive(final MessageEnvelope<CollectionMessages.ReplacementRequest> message) {
        listener.createReplacement(mapper.toCreationRequest(message));
    }
}
