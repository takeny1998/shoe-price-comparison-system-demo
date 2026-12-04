package kr.system.reselling.shoes.service.integration.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.outbox.model.contribution.IntegrationContributionOutboxMessage;
import kr.system.reselling.shoes.outbox.OutboxStatus;

import java.util.function.BiConsumer;

public interface IntegrationContributionRequestMessagePublisher {

    void publish(@NonNull IntegrationContributionOutboxMessage message,
                 @NonNull BiConsumer<IntegrationContributionOutboxMessage, OutboxStatus> outboxCallback);
}
