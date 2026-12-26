package demo.replacement.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.domain.valueobject.ContributionStatus;
import demo.common.messaging.OpportunityMessages;
import demo.replacement.application.ports.input.message.listener.ReplacementMessageListener;
import demo.replacement.messaging.exception.ReplacementMessagingException;
import demo.replacement.messaging.mapper.ReplacementMessagingDataMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class UpdateResponseMemoryListener {
    private final ReplacementMessageListener listener;
    private final ReplacementMessagingDataMapper mapper;

    public void receive(final MessageEnvelope<OpportunityMessages.ContributionResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new ReplacementMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final ReplacementMessageListener.UpdateResponse response = mapper.toUpdateResponse(message, sagaId);
        if (response.status() != ContributionStatus.FAILED && response.updateId() == null) {
            throw new ReplacementMessagingException("변경 완료 또는 취소 응답에는 변경 ID가 필요합니다.");
        }
        switch (response.status()) {
            case COMPLETED -> listener.onUpdateCompleted(response);
            case FAILED -> listener.onUpdateFailed(response);
            case CANCELLED -> listener.onUpdateCancelled(response);
        }
    }
}
