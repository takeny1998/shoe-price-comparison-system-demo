package demo.opportunity.messaging.listener.memory;

import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.OpportunityMessages;
import demo.opportunity.application.ports.input.message.listener.OpportunityMessageListener;
import demo.opportunity.messaging.exception.OpportunityMessagingException;
import demo.opportunity.messaging.mapper.ContributionMessagingDataMapper;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ContributionRequestMemoryListener {
    private final OpportunityMessageListener listener;
    private final ContributionMessagingDataMapper mapper = new ContributionMessagingDataMapper();

    public void receive(final MessageEnvelope<OpportunityMessages.ContributionCommand> message) {
        final UUID sagaId = message.sagaId();
        if (sagaId == null) {
            throw new OpportunityMessagingException("사가 메시지에는 sagaId가 필요합니다.");
        }
        final OpportunityMessages.ContributionCommand command = message.payload();
        switch (command.action()) {
            case PENDING -> listener.createContribution(mapper.toContributionRequest(
                    command.contribution().orElseThrow(() -> new OpportunityMessagingException("기여 요청의 관측 자료가 필요합니다.")),
                    message.flowId(), sagaId));
            case CANCELLING -> listener.cancelContribution(mapper.toCancellationRequest(command.integrationId(), message.flowId(), sagaId));
            case null -> throw new OpportunityMessagingException("기여 요청 상태가 필요합니다.");
        }
    }
}
