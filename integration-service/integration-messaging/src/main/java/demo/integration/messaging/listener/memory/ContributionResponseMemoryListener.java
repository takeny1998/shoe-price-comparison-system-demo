package demo.integration.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.integration.application.ports.input.message.listener.IntegrationMessageListener;
import demo.integration.messaging.exception.IntegrationMessagingException;
import demo.integration.messaging.mapper.IntegrationMessagingDataMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ContributionResponseMemoryListener {
    private final IntegrationMessageListener listener;
    private final IntegrationMessagingDataMapper mapper = new IntegrationMessagingDataMapper();

    public void receive(final MessageEnvelope<OpportunityMessages.ContributionResponse> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new IntegrationMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final IntegrationMessageListener.ContributionResponse response = mapper.toContributionResponse(message, sagaId);
        switch (message.payload().status()) {
            case "COMPLETED" -> listener.onContributionCompleted(response);
            case "FAILED" -> listener.onContributionFailed(response);
            case "CANCELLED" -> listener.onContributionCancelled(response);
            case null, default -> throw new IntegrationMessagingException("알 수 없는 기여 응답 상태입니다.");
        }
    }
}
