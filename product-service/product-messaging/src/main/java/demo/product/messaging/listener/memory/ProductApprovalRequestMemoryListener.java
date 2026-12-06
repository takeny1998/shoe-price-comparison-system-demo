package demo.product.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.product.application.ports.input.message.listener.ProductMessageListener;
import demo.product.messaging.exception.ProductMessagingException;
import demo.product.messaging.mapper.ProductMessagingDataMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductApprovalRequestMemoryListener {
    private final ProductMessageListener listener;
    private final ProductMessagingDataMapper mapper = new ProductMessagingDataMapper();

    public void receive(final MessageEnvelope<ProductMessages.ApprovalRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new ProductMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final ProductMessageListener.ApprovalRequest request = mapper.toApprovalRequest(message, sagaId);
        if (message.payload().cancellation()) {
            listener.cancelIntegration(request);
        } else {
            listener.approveIntegration(request);
        }
    }
}
