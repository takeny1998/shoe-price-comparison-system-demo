package kr.system.reselling.shoes.service.opportunity.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.outbox.model.integration.IntegrationOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.function.BiConsumer;

public interface ContributionResponseMessagePublisher {

    void publish(@NonNull IntegrationOutboxMessage message,
                 @NonNull BiConsumer<IntegrationOutboxMessage, OutboxStatus> outboxCallback);

}
