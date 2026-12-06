package demo.member.messaging;

import demo.common.domain.ProfitCalculationStatus;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationResponse;
import demo.member.application.ports.input.NotificationMessageListener;

@RequiredArgsConstructor
public final class MemberProfitResponseMessageAdapter {
    private final NotificationMessageListener listener;

    public void receive(final MessageEnvelope<ProfitCalculationResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new IllegalArgumentException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final demo.common.messaging.ProductMessages.ProfitCalculationResponse payload = message.payload();
        final demo.member.application.ports.input.NotificationMessageListener.ProfitCalculationResponse response = new NotificationMessageListener.ProfitCalculationResponse(
                sagaId,
                payload.profitId(), new MemberId(payload.memberId()), payload.status(),
                payload.profit() == null ? null : new Money(payload.profit()), payload.failures());
        if (payload.status() == ProfitCalculationStatus.COMPLETED) {
            listener.onProfitCalculationCompleted(response);
        } else {
            listener.onProfitCalculationFailed(response);
        }
    }
}
