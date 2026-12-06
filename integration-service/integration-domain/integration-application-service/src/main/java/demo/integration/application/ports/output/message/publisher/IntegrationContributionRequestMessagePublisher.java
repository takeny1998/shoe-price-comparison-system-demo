package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Contribution;
import java.util.UUID;

public interface IntegrationContributionRequestMessagePublisher {
    void publish(UUID messageId, UUID flowId, UUID sagaId, Contribution payload);
}
