package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage.Approval;
import demo.outbox.OutboxStatus;
import java.util.function.BiConsumer;

public interface ProductApprovalRequestMessagePublisher {
    void publish(ObservationOutboxMessage<Approval> message, BiConsumer<ObservationOutboxMessage<?>, OutboxStatus> callback);
}
