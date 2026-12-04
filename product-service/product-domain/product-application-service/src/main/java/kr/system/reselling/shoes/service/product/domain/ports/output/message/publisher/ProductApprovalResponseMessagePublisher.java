package kr.system.reselling.shoes.service.product.domain.ports.output.message.publisher;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.service.product.domain.outbox.model.integration.IntegrationOutboxMessage;

import java.util.function.BiConsumer;

public interface ProductApprovalResponseMessagePublisher {

    void publish(@NonNull IntegrationOutboxMessage message, @NonNull BiConsumer<IntegrationOutboxMessage, OutboxStatus> outboxCallback);
}
