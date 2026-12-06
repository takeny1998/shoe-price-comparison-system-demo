package demo.member.messaging.mapper;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationRequest;
import demo.common.messaging.ProductMessages.ProfitCalculationResponse;
import demo.member.application.ports.input.message.listener.NotificationMessageListener;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import java.util.UUID;

public final class ProductProfitCalculationMessagingDataMapper {
    public ProfitCalculationRequest toProfitCalculationRequest(final CreationRequest candidate, final CalculationRequest request) {
        return new ProfitCalculationRequest(candidate.profitId(), candidate.memberId().value(),
                candidate.buyingProductId().value(), candidate.buyingObservationId().value(),
                candidate.sellingProductId().value(), candidate.sellingObservationId().value(),
                candidate.buyingPrice().amount(), candidate.sellingPrice().amount(), request.grade().level());
    }

    public NotificationMessageListener.ProfitCalculationResponse toProfitCalculationResponse(final MessageEnvelope<ProfitCalculationResponse> message, final UUID sagaId) {
        final demo.common.messaging.ProductMessages.ProfitCalculationResponse payload = message.payload();
        return new NotificationMessageListener.ProfitCalculationResponse(
                sagaId,
                payload.profitId(), new MemberId(payload.memberId()), payload.status(),
                payload.profit() == null ? null : new Money(payload.profit()), payload.failures());
    }
}
