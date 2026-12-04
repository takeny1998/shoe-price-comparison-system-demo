package kr.system.reselling.shoes.service.member.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.outbox.model.opportunity.OpportunityOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.function.BiConsumer;

public interface OpportunityResponseMessagePublisher {
    void publish(@NonNull OpportunityOutboxMessage message,
                 @NonNull BiConsumer<OpportunityOutboxMessage, OutboxStatus> callback);
}
