package demo.opportunity.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import demo.opportunity.messaging.exception.OpportunityMessagingException;
import demo.opportunity.messaging.mapper.OpportunityMessagingDataMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitReleaseRequestMemoryListener {
    private final OpportunityMessageListener listener;
    private final OpportunityMessagingDataMapper mapper = new OpportunityMessagingDataMapper();

    public void receive(final MessageEnvelope<OpportunityMessages.ReleaseRequest> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new OpportunityMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        listener.releaseProfits(mapper.toReleaseRequest(message, sagaId));
    }
}
