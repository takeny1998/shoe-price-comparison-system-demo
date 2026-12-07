package demo.integration.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageEnvelope;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Approval;
import demo.integration.application.ports.output.message.publisher.ProductApprovalRequestMessagePublisher;
import demo.integration.messaging.mapper.IntegrationMessagingDataMapper;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductApprovalRequestMemoryPublisher implements ProductApprovalRequestMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final IntegrationMessagingDataMapper mapper = new IntegrationMessagingDataMapper();

    @Override
    public void publish(final ObservationOutboxMessage<Approval> message, final BiConsumer<ObservationOutboxMessage<?>, OutboxStatus> callback) {
        MemoryPublication.send(message, callback, () -> {
            transport.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.saga().orElseThrow().sagaId(), mapper.toApprovalRequest(message.payload())));
        });
    }
}
