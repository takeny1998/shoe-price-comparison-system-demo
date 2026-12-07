package demo.member.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.domain.valueobject.ProfitCalculationStatus;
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
        if (response.status() == ProfitCalculationStatus.COMPLETED) {
            listener.onProfitCalculationCompleted(response);
        } else {
            listener.onProfitCalculationFailed(response);
        }
    }
}
