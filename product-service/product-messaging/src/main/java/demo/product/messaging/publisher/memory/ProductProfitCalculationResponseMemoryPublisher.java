package demo.product.messaging.publisher.memory;

import demo.common.messaging.MessageEnvelope;
import demo.product.application.ports.output.message.publisher.ProductProfitCalculationResponseMessagePublisher;
import demo.product.application.ports.output.repository.ProductOutboxDispatchRepository.ProfitResponse;
import demo.product.messaging.mapper.ProductMessagingDataMapper;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductProfitCalculationResponseMemoryPublisher implements ProductProfitCalculationResponseMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final ProductMessagingDataMapper mapper = new ProductMessagingDataMapper();

    @Override
    public void publish(final UUID messageId, final UUID flowId, final Optional<UUID> sagaId, final ProfitResponse payload) {
        transport.accept(new MessageEnvelope<>(messageId, flowId, sagaId.orElse(null), mapper.toProfitCalculationResponse(payload)));
    }
}
