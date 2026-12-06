package demo.integration.application.ports.output.repository;

import demo.integration.application.outbox.model.IntegrationRequestOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;

public interface IntegrationOutboxDispatchRepository {
    List<IntegrationRequestOutboxMessage<?>> findByOutboxStatus(OutboxStatus status);
}
