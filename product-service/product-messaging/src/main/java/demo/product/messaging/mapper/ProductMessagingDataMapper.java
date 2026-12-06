package demo.product.messaging.mapper;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.product.application.ports.input.message.listener.ProductMessageListener;
import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ApprovalResponse;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.IntegrationRequest;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ProfitResponse;
import java.util.UUID;

public final class ProductMessagingDataMapper {
    public ProductMessages.IntegrationCreation toIntegrationCreation(final IntegrationRequest payload) {
        return new ProductMessages.IntegrationCreation(
                payload.productId().value(), payload.observationId().value(), payload.revision(),
                payload.catalogEntryId().value(), payload.market().marketCode(), payload.market().marketProductCode(),
                payload.tradeType().name(), payload.price().amount(), payload.observedAt(),
                payload.integratedAt(), payload.validUntil());
    }

    public ProductMessages.ApprovalResponse toApprovalResponse(final ApprovalResponse payload) {
        return new ProductMessages.ApprovalResponse(payload.integrationId().value(),
                payload.status().name(), payload.cancellation(), payload.failures());
    }

    public ProductMessages.ProfitCalculationResponse toProfitCalculationResponse(final ProfitResponse payload) {
        return new ProductMessages.ProfitCalculationResponse(payload.profitId(),
                payload.memberId().value(), payload.status(), payload.profit().map(Money::amount).orElse(null),
                payload.failures());
    }

    public ProductMessageListener.ApprovalRequest toApprovalRequest(final MessageEnvelope<ProductMessages.ApprovalRequest> message, final UUID sagaId) {
        final demo.common.messaging.ProductMessages.ApprovalRequest payload = message.payload();
        return new ProductMessageListener.ApprovalRequest(message.flowId(),
                sagaId,
                new IntegrationId(payload.integrationId()), new ObservationId(payload.observationId()),
                payload.revision());
    }

    public ProfitCalculationRequest toProfitCalculationRequest(final MessageEnvelope<ProductMessages.ProfitCalculationRequest> message, final UUID sagaId) {
        final ProductMessages.ProfitCalculationRequest payload = message.payload();
        return new ProfitCalculationRequest(
                message.flowId(), sagaId, payload.profitId(), new MemberId(payload.memberId()),
                new ProductId(payload.buyingProductId()), new ObservationId(payload.buyingObservationId()),
                new ProductId(payload.sellingProductId()), new ObservationId(payload.sellingObservationId()),
                new Money(payload.buyingPrice()), new Money(payload.sellingPrice()), payload.gradeLevel());
    }
}
