package demo.integration.application.ports.output.message.publisher;

import demo.integration.application.ports.output.repository.IntegrationOutboxDispatchRepository.Approval;
import java.util.UUID;

public interface ProductApprovalRequestMessagePublisher {
    void publish(UUID messageId, UUID flowId, UUID sagaId, Approval payload);
}
