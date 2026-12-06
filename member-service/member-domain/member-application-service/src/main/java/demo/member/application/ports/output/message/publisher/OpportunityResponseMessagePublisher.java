package demo.member.application.ports.output.message.publisher;

import demo.member.application.outbox.model.opportunity.Receipt;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface OpportunityResponseMessagePublisher {
    void publish(Receipt receipt, BiConsumer<Receipt, OutboxStatus> callback);
}
