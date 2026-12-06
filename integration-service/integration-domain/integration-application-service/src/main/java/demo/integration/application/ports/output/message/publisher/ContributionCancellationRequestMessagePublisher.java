package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Cancellation;
import java.util.UUID;

public interface ContributionCancellationRequestMessagePublisher {
    void publish(UUID messageId, UUID flowId, UUID sagaId, Cancellation payload);
}
