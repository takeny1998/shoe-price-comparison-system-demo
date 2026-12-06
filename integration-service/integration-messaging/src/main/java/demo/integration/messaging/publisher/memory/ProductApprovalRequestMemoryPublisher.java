package demo.integration.messaging.publisher.memory;

import demo.common.messaging.MessageEnvelope;
import demo.integration.application.ports.output.message.publisher.ProductApprovalRequestMessagePublisher;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Approval;
import demo.integration.messaging.mapper.IntegrationMessagingDataMapper;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductApprovalRequestMemoryPublisher implements ProductApprovalRequestMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final IntegrationMessagingDataMapper mapper = new IntegrationMessagingDataMapper();

    @Override
    public void publish(final UUID messageId, final UUID flowId, final UUID sagaId, final Approval payload) {
        transport.accept(new MessageEnvelope<>(messageId, flowId, sagaId, mapper.toApprovalRequest(payload)));
    }
}
