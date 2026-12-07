package demo.member.application.ports.output.message.publisher;

import demo.member.application.outbox.model.opportunity.OpportunityOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface OpportunityResponseMessagePublisher {
    void publish(OpportunityOutboxMessage receipt, BiConsumer<OpportunityOutboxMessage, OutboxStatus> callback);
}
