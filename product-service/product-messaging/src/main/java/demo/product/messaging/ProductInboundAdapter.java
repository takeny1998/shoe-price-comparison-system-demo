package demo.product.messaging;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.product.application.ports.input.ProductMessageListener;

public final class ProductInboundAdapter {
    private final ProductMessageListener listener;

    public ProductInboundAdapter(final ProductMessageListener listener) {
        this.listener = listener;
    }

    public void receiveInterpretation(final MessageEnvelope<ProductMessages.CatalogInterpretation> message) {
        final var payload = message.payload();
        listener.onReintegrationRequest(new ProductMessageListener.ReintegrationRequest(
                message.messageId(), message.flowId(), new ProductId(payload.productId()),
                new ObservationId(payload.observationId()), new CatalogEntryId(payload.catalogEntryId()),
                payload.changedAt()));
    }

    public void receiveApproval(final MessageEnvelope<ProductMessages.ApprovalRequest> message) {
        final var payload = message.payload();
        final var request = new ProductMessageListener.ApprovalRequest(message.flowId(), message.sagaId(),
                new IntegrationId(payload.integrationId()), new ObservationId(payload.observationId()),
                payload.revision());
        if (payload.cancellation()) {
            listener.cancelIntegration(request);
        } else {
            listener.approveIntegration(request);
        }
    }

    public void receiveCalculation(final MessageEnvelope<ProductMessages.ProfitCalculationRequest> message) {
        final var payload = message.payload();
        listener.calculateProfit(new ProductMessageListener.ProfitCalculationRequest(message.flowId(), message.sagaId(),
                payload.profitId(), new MemberId(payload.memberId()), new ProductId(payload.buyingProductId()),
                new ObservationId(payload.buyingObservationId()), new ProductId(payload.sellingProductId()),
                new ObservationId(payload.sellingObservationId()), new Money(payload.buyingPrice()),
                new Money(payload.sellingPrice()), payload.gradeLevel()));
    }
}
