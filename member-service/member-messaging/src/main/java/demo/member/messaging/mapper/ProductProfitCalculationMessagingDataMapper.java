package demo.member.messaging.mapper;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationRequest;
import demo.common.messaging.ProductMessages.ProfitCalculationResponse;
import demo.member.application.outbox.model.product.CalculationRequest;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import java.util.UUID;

public final class ProductProfitCalculationMessagingDataMapper {
    public ProfitCalculationRequest toProfitCalculationRequest(final CreationRequest candidate, final CalculationRequest request) {
        return ProfitCalculationRequest.builder()
                .profitId(candidate.profitId())
                .memberId(candidate.memberId().value())
                .buyingProductId(candidate.buyingProductId().value())
                .buyingObservationId(candidate.buyingObservationId().value())
                .sellingProductId(candidate.sellingProductId().value())
                .sellingObservationId(candidate.sellingObservationId().value())
                .buyingPrice(candidate.buyingPrice().amount())
                .sellingPrice(candidate.sellingPrice().amount())
                .gradeLevel(request.payload().grade().level())
                .build();
    }

    public NotificationMessageListener.ProfitCalculationResponse toProfitCalculationResponse(final MessageEnvelope<ProfitCalculationResponse> message, final UUID sagaId) {
        final demo.common.messaging.ProductMessages.ProfitCalculationResponse payload = message.payload();
        return NotificationMessageListener.ProfitCalculationResponse.builder()
                .sagaId(sagaId)
                .profitId(payload.profitId())
                .memberId(new MemberId(payload.memberId()))
                .status(payload.status())
                .profit(payload.profit() == null ? null : new Money(payload.profit()))
                .failures(payload.failures())
                .build();
    }
}
