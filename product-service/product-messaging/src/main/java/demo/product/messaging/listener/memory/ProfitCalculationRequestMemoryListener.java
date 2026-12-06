package demo.product.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.product.application.exception.QuoteReferenceMismatchException;
import demo.product.application.ports.input.message.listener.ProductMessageListener;
import demo.product.application.ports.input.message.listener.ProfitCalculationRequest;
import demo.product.messaging.exception.ProductMessagingException;
import demo.product.messaging.mapper.ProductMessagingDataMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitCalculationRequestMemoryListener {
    private final ProductMessageListener listener;
    private final ProductMessagingDataMapper mapper = new ProductMessagingDataMapper();

    public void receive(final MessageEnvelope<ProductMessages.ProfitCalculationRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new ProductMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final ProfitCalculationRequest request = mapper.toProfitCalculationRequest(message, sagaId);
        try {
            listener.calculateProfit(request);
        } catch (final QuoteReferenceMismatchException failure) {
            throw new ProductMessagingException("견적 요청의 관측 참조가 일치하지 않습니다.", failure);
        }
    }
}
