package demo.replacement.messaging.listener.memory;

import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MessageEnvelope;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.exception.ReplacementMessagingException;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class CollectionApprovalResponseMemoryListener {
    private final ReplacementMessageListener listener;

    private final ReplacementMessagingDataMapper mapper;

    public void receive(final MessageEnvelope<CollectionMessages.ApprovalResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new ReplacementMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }

        listener.onApprovalResponse(mapper.toApprovalResponse(message, sagaId));
    }
}
