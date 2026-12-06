package demo.member.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationResponse;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;
import demo.member.messaging.exception.MemberMessagingException;
import demo.member.messaging.mapper.ProductProfitCalculationMessagingDataMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitCalculationResponseMemoryListener {
    private final NotificationMessageListener listener;
    private final ProductProfitCalculationMessagingDataMapper mapper = new ProductProfitCalculationMessagingDataMapper();

    public void receive(final MessageEnvelope<ProfitCalculationResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new MemberMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final NotificationMessageListener.ProfitCalculationResponse response = mapper.toProfitCalculationResponse(message, sagaId);
        switch (message.payload().status()) {
            case COMPLETED -> listener.onProfitCalculationCompleted(response);
            case FAILED -> listener.onProfitCalculationFailed(response);
            case PENDING -> throw new MemberMessagingException("처리 중인 견적은 응답할 수 없습니다.");
            case null -> throw new MemberMessagingException("견적 응답 상태가 필요합니다.");
        }
    }
}
