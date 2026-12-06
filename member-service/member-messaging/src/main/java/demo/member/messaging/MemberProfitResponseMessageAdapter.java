package demo.member.messaging;

import java.util.Objects;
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
        final demo.common.messaging.ProductMessages.ProfitCalculationResponse payload = message.payload();
        final demo.member.application.ports.input.NotificationMessageListener.ProfitCalculationResponse response = new NotificationMessageListener.ProfitCalculationResponse(
                Objects.requireNonNull(message.sagaId(), "사가 메시지에는 sagaId가 필요합니다."),
                payload.profitId(), new MemberId(payload.memberId()),
                payload.profit() == null ? null : new Money(payload.profit()), payload.failures());
        if (payload.failures().isEmpty()) {
            listener.onProfitCalculationCompleted(response);
        } else {
            listener.onProfitCalculationFailed(response);
        }
    }
}
