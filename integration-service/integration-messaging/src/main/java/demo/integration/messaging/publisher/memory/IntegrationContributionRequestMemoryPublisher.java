package demo.integration.messaging.publisher.memory;

import demo.common.messaging.MessageEnvelope;
import demo.integration.application.ports.output.message.publisher.IntegrationContributionRequestMessagePublisher;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Contribution;
import demo.integration.messaging.mapper.IntegrationMessagingDataMapper;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationContributionRequestMemoryPublisher implements IntegrationContributionRequestMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final IntegrationMessagingDataMapper mapper = new IntegrationMessagingDataMapper();

    @Override
    public void publish(final UUID messageId, final UUID flowId, final UUID sagaId, final Contribution payload) {
        transport.accept(new MessageEnvelope<>(messageId, flowId, sagaId, mapper.toContributionRequest(payload)));
    }
}
