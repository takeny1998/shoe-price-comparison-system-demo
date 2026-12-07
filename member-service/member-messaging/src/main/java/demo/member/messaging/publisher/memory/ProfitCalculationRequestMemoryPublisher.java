package demo.member.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationRequest;
import demo.member.application.outbox.model.product.ProductOutboxMessage;
import demo.member.application.outbox.model.product.ProductEventPayload;
import demo.member.application.ports.output.message.publisher.ProfitCalculationRequestMessagePublisher;
import demo.member.messaging.mapper.ProductProfitCalculationMessagingDataMapper;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitCalculationRequestMemoryPublisher implements ProfitCalculationRequestMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final ProductProfitCalculationMessagingDataMapper mapper = new ProductProfitCalculationMessagingDataMapper();

    @Override
    public void publish(final ProductOutboxMessage request, final BiConsumer<ProductOutboxMessage, OutboxStatus> callback) {
        MemoryPublication.send(request, callback, () -> {
            final ProductEventPayload candidate = request.payload();
            final ProfitCalculationRequest payload = mapper.toProfitCalculationRequest(candidate);
            transport.accept(new MessageEnvelope<>(request.messageId(), candidate.flowId(), request.sagaId(), payload));
        });
    }
}
