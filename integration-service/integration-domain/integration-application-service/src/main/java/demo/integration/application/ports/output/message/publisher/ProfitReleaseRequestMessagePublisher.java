package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Release;
import java.util.UUID;

public interface ProfitReleaseRequestMessagePublisher {
    void publish(UUID messageId, UUID flowId, UUID sagaId, Release payload);
}
