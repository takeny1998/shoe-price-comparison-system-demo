package demo.member.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.common.messaging.MessageEnvelope;
import demo.common.messaging.ProductMessages.ProfitCalculationRequest;
import demo.member.application.ports.input.message.listener.NotificationMessageListener.CreationRequest;
import demo.member.application.ports.output.message.publisher.ProfitCalculationRequestMessagePublisher;
import demo.member.application.ports.output.repository.ProductOutboxRepository.CalculationRequest;
import demo.member.messaging.mapper.ProductProfitCalculationMessagingDataMapper;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitCalculationRequestMemoryPublisher implements ProfitCalculationRequestMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final ProductProfitCalculationMessagingDataMapper mapper = new ProductProfitCalculationMessagingDataMapper();

    @Override
    public void publish(final CalculationRequest request, final BiConsumer<CalculationRequest, OutboxStatus> callback) {
        MemoryPublication.send(request, callback, () -> {
            final CreationRequest candidate = request.candidate();
            final ProfitCalculationRequest payload = mapper.toProfitCalculationRequest(candidate, request);
            transport.accept(new MessageEnvelope<>(request.messageId(), candidate.flowId(), request.sagaId(), payload));
        });
    }
}
