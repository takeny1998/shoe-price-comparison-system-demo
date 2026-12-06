package demo.product.messaging;

import demo.product.messaging.exception.ProductMessagingException;
import demo.product.application.exception.QuoteReferenceMismatchException;
import java.util.UUID;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.common.messaging.ProductMessages.CatalogInterpretation;
import demo.common.messaging.ProductMessages.ProfitCalculationRequest;
import demo.product.application.ports.input.ProductMessageListener;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductInboundAdapter {
    private final ProductMessageListener listener;

    public void receiveInterpretation(final MessageEnvelope<ProductMessages.CatalogInterpretation> message) {
        final CatalogInterpretation payload = message.payload();
        listener.onReintegrationRequest(new ProductMessageListener.ReintegrationRequest(
                message.messageId(), message.flowId(), new ProductId(payload.productId()),
                new ObservationId(payload.observationId()), new CatalogEntryId(payload.catalogEntryId()),
                payload.changedAt()));
    }

    public void receiveApproval(final MessageEnvelope<ProductMessages.ApprovalRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new ProductMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final demo.common.messaging.ProductMessages.ApprovalRequest payload = message.payload();
        final demo.product.application.ports.input.ProductMessageListener.ApprovalRequest request = new ProductMessageListener.ApprovalRequest(message.flowId(),
                sagaId,
                new IntegrationId(payload.integrationId()), new ObservationId(payload.observationId()),
                payload.revision());
        if (payload.cancellation()) {
            listener.cancelIntegration(request);
        } else {
            listener.approveIntegration(request);
        }
    }

    public void receiveCalculation(final MessageEnvelope<ProductMessages.ProfitCalculationRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new ProductMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final ProfitCalculationRequest payload = message.payload();
        final ProductMessageListener.ProfitCalculationRequest request = new ProductMessageListener.ProfitCalculationRequest(
                message.flowId(), sagaId, payload.profitId(), new MemberId(payload.memberId()),
                new ProductId(payload.buyingProductId()), new ObservationId(payload.buyingObservationId()),
                new ProductId(payload.sellingProductId()), new ObservationId(payload.sellingObservationId()),
                new Money(payload.buyingPrice()), new Money(payload.sellingPrice()), payload.gradeLevel());
        try {
            listener.calculateProfit(request);
        } catch (final QuoteReferenceMismatchException failure) {
            throw new ProductMessagingException("견적 요청의 관측 참조가 일치하지 않습니다.", failure);
        }
    }
}
