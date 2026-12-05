package demo.member.messaging;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationResponse;
import demo.member.application.ports.input.NotificationMessageListener;

public final class MemberProfitResponseMessageAdapter {
    private final NotificationMessageListener listener;

    public MemberProfitResponseMessageAdapter(final NotificationMessageListener listener) {
        this.listener = listener;
    }

    public void receive(final MessageEnvelope<ProfitCalculationResponse> message) {
        final var payload = message.payload();
        final var response = new NotificationMessageListener.ProfitCalculationResponse(message.sagaId(),
                payload.profitId(), new MemberId(payload.memberId()),
                payload.profit() == null ? null : new Money(payload.profit()), payload.failures());
        if (payload.failures().isEmpty()) {
            listener.onProfitCalculationCompleted(response);
        } else {
            listener.onProfitCalculationFailed(response);
        }
    }
}
