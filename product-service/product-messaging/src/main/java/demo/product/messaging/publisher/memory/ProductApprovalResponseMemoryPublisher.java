package demo.product.messaging.publisher.memory;

import demo.common.messaging.MessageEnvelope;
import demo.product.application.ports.output.message.publisher.ProductApprovalResponseMessagePublisher;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ApprovalResponse;
import demo.product.messaging.mapper.ProductMessagingDataMapper;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductApprovalResponseMemoryPublisher implements ProductApprovalResponseMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final ProductMessagingDataMapper mapper = new ProductMessagingDataMapper();

    @Override
    public void publish(final UUID messageId, final UUID flowId, final Optional<UUID> sagaId, final ApprovalResponse payload) {
        transport.accept(new MessageEnvelope<>(messageId, flowId, sagaId.orElse(null), mapper.toApprovalResponse(payload)));
    }
}
