package demo.member.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.member.application.ports.output.repository.OpportunityOutboxRepository.Receipt;

public interface OpportunityResponseMessagePublisher {
    void publish(Receipt receipt, BiConsumer<Receipt, OutboxStatus> callback);
}
