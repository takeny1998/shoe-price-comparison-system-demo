package demo.opportunity.messaging.publisher.memory;

import demo.common.messaging.MessageEnvelope;
import demo.opportunity.application.ports.output.message.publisher.ContributionResponseMessagePublisher;
import demo.opportunity.messaging.mapper.OpportunityMessagingDataMapper;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ContributionResponseMemoryPublisher implements ContributionResponseMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final OpportunityMessagingDataMapper mapper = new OpportunityMessagingDataMapper();

    @Override
    public void publish(final demo.opportunity.application.ports.output.repository.IntegrationOutboxRepository.ContributionResponse response) {
        final demo.common.messaging.OpportunityMessages.ContributionResponse payload = mapper.toContributionResponse(response);
        transport.accept(new MessageEnvelope<>(response.messageId(), response.flowId(), response.sagaId(), payload));
    }
}
