package demo.integration.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import demo.integration.messaging.exception.IntegrationMessagingException;
import demo.integration.messaging.mapper.IntegrationMessagingDataMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductApprovalResponseMemoryListener {
    private final IntegrationMessageListener listener;
    private final IntegrationMessagingDataMapper mapper = new IntegrationMessagingDataMapper();

    public void receive(final MessageEnvelope<ProductMessages.ApprovalResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new IntegrationMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final IntegrationMessageListener.ApprovalResponse response = mapper.toApprovalResponse(message, sagaId);
        switch (message.payload().status()) {
            case "APPROVED" -> listener.onIntegrationApproved(response);
            case "FAILED" -> listener.onIntegrationFailed(response);
            case "CANCELLED" -> listener.onIntegrationCancelled(response);
            case null, default -> throw new IntegrationMessagingException("알 수 없는 승인 응답 상태입니다.");
        }
    }
}
