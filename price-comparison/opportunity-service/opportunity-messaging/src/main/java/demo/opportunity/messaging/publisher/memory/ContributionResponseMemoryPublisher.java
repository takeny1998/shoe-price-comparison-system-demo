package demo.opportunity.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.common.messaging.MessageEnvelope;
import demo.opportunity.application.outbox.model.replacement.ReplacementOutboxMessage;
import demo.opportunity.application.ports.output.message.publisher.ContributionResponseMessagePublisher;
import demo.opportunity.messaging.mapper.OpportunityMessagingDataMapper;
import demo.outbox.OutboxStatus;
import demo.outbox.OutboxJson;
import demo.opportunity.application.outbox.model.replacement.UpdateResponseEventPayload;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ContributionResponseMemoryPublisher implements ContributionResponseMessagePublisher {
    private final Consumer<MessageEnvelope<?>> transport;
    private final OpportunityMessagingDataMapper mapper;

    @Override
    public void publish(final ReplacementOutboxMessage response, final BiConsumer<ReplacementOutboxMessage, OutboxStatus> callback) {
        MemoryPublication.send(response, callback, () -> {
            final demo.common.messaging.OpportunityMessages.ContributionResponse payload = mapper.toContributionResponse(OutboxJson.read(response.payload(), UpdateResponseEventPayload.class));
            transport.accept(new MessageEnvelope<>(response.messageId(), response.flowId(), response.sagaId(), payload));
        });
    }
}
