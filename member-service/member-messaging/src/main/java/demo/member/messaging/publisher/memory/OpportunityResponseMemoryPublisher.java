package demo.member.messaging.publisher.memory;

import demo.common.messaging.MemoryPublication;
import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.member.application.ports.output.message.publisher.OpportunityResponseMessagePublisher;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityResponseMemoryPublisher implements OpportunityResponseMessagePublisher {
    private final Consumer<OpportunityOutboxMessage> transport;

    @Override
    public void publish(final OpportunityOutboxMessage receipt, final BiConsumer<OpportunityOutboxMessage, OutboxStatus> callback) {
        MemoryPublication.send(receipt, callback, () -> {
            transport.accept(receipt);
        });
    }
}
