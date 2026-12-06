package demo.member.messaging;

import demo.member.messaging.exception.MemberMessagingException;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationResponse;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;

@RequiredArgsConstructor
public final class MemberProfitResponseMessageAdapter {
    private final NotificationMessageListener listener;

    public void receive(final MessageEnvelope<ProfitCalculationResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new MemberMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final demo.common.messaging.ProductMessages.ProfitCalculationResponse payload = message.payload();
        final demo.member.application.ports.input.message.listener.NotificationMessageListener.ProfitCalculationResponse response = new NotificationMessageListener.ProfitCalculationResponse(
                sagaId,
                payload.profitId(), new MemberId(payload.memberId()), payload.status(),
                payload.profit() == null ? null : new Money(payload.profit()), payload.failures());
        switch (payload.status()) {
            case COMPLETED -> listener.onProfitCalculationCompleted(response);
            case FAILED -> listener.onProfitCalculationFailed(response);
            case PENDING -> throw new MemberMessagingException("처리 중인 견적은 응답할 수 없습니다.");
            case null -> throw new MemberMessagingException("견적 응답 상태가 필요합니다.");
        }
    }
}
