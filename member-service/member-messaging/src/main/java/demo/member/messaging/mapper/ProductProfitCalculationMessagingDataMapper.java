package demo.member.messaging.mapper;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.member.messaging.exception.MemberMessagingException;
import demo.common.domain.valueobject.Money;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationRequest;
import demo.common.messaging.ProductMessages.ProfitCalculationResponse;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;
import demo.member.application.outbox.model.product.ProductEventPayload;
import java.util.UUID;

public final class ProductProfitCalculationMessagingDataMapper {
    public ProfitCalculationRequest toProfitCalculationRequest(final ProductEventPayload candidate) {
        return ProfitCalculationRequest.builder()
                .profitId(candidate.profitId())
                .memberId(candidate.memberId().value())
                .buyingProductId(candidate.buyingProductId().value())
                .buyingObservationId(candidate.buyingObservationId().value())
                .sellingProductId(candidate.sellingProductId().value())
                .sellingObservationId(candidate.sellingObservationId().value())
                .buyingPrice(candidate.buyingPrice().amount())
                .sellingPrice(candidate.sellingPrice().amount())
                .gradeLevel(candidate.grade().level())
                .build();
    }

    public NotificationMessageListener.ProfitCalculationResponse toProfitCalculationResponse(final MessageEnvelope<ProfitCalculationResponse> message, final UUID sagaId) {
        final demo.common.messaging.ProductMessages.ProfitCalculationResponse payload = message.payload();
        return NotificationMessageListener.ProfitCalculationResponse.builder()
                .sagaId(sagaId)
                .profitId(payload.profitId())
                .memberId(new MemberId(payload.memberId()))
                .status(switch (payload.status()) {
                    case "COMPLETED" -> ProfitCalculationStatus.COMPLETED;
                    case "FAILED" -> ProfitCalculationStatus.FAILED;
                    case "PENDING" -> throw new MemberMessagingException("처리 중인 견적은 응답할 수 없습니다.");
                    case null -> throw new MemberMessagingException("견적 응답 상태가 필요합니다.");
                    default -> throw new MemberMessagingException("알 수 없는 견적 응답 상태입니다.");
                })
                .profit(payload.profit() == null ? null : new Money(payload.profit()))
                .failures(payload.failures())
                .build();
    }
}
