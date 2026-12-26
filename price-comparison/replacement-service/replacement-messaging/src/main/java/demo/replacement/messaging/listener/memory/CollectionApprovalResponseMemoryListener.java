package demo.replacement.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.CollectionMessages;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.exception.ReplacementMessagingException;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CollectionApprovalResponseMemoryListener {
    private final ReplacementMessageListener listener;
    private final ReplacementMessagingDataMapper mapper;

    public void receive(final MessageEnvelope<CollectionMessages.ApprovalResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new ReplacementMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        if (message.payload().cancellation()) {
            throw new ReplacementMessagingException("교체 승인 요청의 취소 응답은 예상되지 않습니다.");
        }
        final ReplacementMessageListener.ApprovalResponse response = mapper.toApprovalResponse(message, sagaId);
        switch (response.status()) {
            case APPROVED -> listener.onReplacementApproved(response);
            case FAILED -> listener.onReplacementFailed(response);
            case CANCELLED -> throw new ReplacementMessagingException("교체 승인 요청의 취소 응답은 예상되지 않습니다.");
        }
    }
}
