package demo.opportunity.application.ports.output.repository;

import demo.common.domain.valueobject.ContributionStatus;
import demo.opportunity.application.outbox.model.integration.IntegrationOutboxMessage;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutboxRepository {
    Optional<IntegrationOutboxMessage> findResponse(UUID sagaId, List<ContributionStatus> contributionStatuses);

    void queueResponse(IntegrationOutboxMessage response);

    void saveResponse(IntegrationOutboxMessage response);

    List<IntegrationOutboxMessage> findResponsesByOutboxStatus(OutboxStatus status);

    void updateResponseStatus(IntegrationOutboxMessage response, OutboxStatus status);
}
