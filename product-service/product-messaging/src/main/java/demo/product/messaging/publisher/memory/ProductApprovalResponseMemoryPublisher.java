package demo.product.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageEnvelope;
import demo.outbox.OutboxStatus;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.ApprovalResponse;
import demo.product.application.ports.output.message.publisher.ProductApprovalResponseMessagePublisher;
import demo.product.messaging.mapper.ProductMessagingDataMapper;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductApprovalResponseMemoryPublisher implements ProductApprovalResponseMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final ProductMessagingDataMapper mapper = new ProductMessagingDataMapper();

    @Override
    public void publish(final IntegrationOutboxMessage<ApprovalResponse> message, final BiConsumer<IntegrationOutboxMessage<?>, OutboxStatus> callback) {
        MemoryPublication.send(message, callback, () -> {
            transport.accept(new MessageEnvelope<>(message.messageId(), message.flowId(), message.sagaId().orElse(null), mapper.toApprovalResponse(message.payload())));
        });
    }
}
