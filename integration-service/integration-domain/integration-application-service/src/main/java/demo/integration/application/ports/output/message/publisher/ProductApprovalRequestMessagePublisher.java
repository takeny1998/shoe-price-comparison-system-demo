package demo.integration.application.ports.output.message.publisher;

import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Transmission;
import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Approval;
import java.util.UUID;

public interface ProductApprovalRequestMessagePublisher {
    void publish(Transmission<Approval> message, BiConsumer<Transmission<?>, OutboxStatus> callback);
}
