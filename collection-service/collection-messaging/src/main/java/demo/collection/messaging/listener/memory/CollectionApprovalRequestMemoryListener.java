package demo.collection.messaging.listener.memory;

import demo.collection.application.ports.input.message.listener.CollectionMessageListener;
import demo.collection.messaging.exception.CollectionMessagingException;
import demo.collection.messaging.mapper.CollectionMessagingDataMapper;
import demo.common.messaging.CollectionMessages;
import demo.common.messaging.MessageEnvelope;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class CollectionApprovalRequestMemoryListener {
    private final CollectionMessageListener listener;

    private final CollectionMessagingDataMapper mapper;

    public void receive(final MessageEnvelope<CollectionMessages.ApprovalRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new CollectionMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }

        final CollectionMessageListener.ApprovalRequest request = mapper.toApprovalRequest(message, sagaId);
        if (message.payload().cancellation()) {
            listener.cancelReplacement(request);
        } else {
            listener.approveReplacement(request);
        }
    }
}
