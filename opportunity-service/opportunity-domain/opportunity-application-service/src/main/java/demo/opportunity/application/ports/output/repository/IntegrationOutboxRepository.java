package demo.opportunity.application.ports.output.repository;

import demo.opportunity.application.outbox.model.integration.ContributionResponse;
import demo.outbox.OutboxStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutboxRepository {
    Optional<ContributionResponse> findResponse(UUID sagaId, boolean cancellation);

    void queueResponse(ContributionResponse response);

    void saveResponse(ContributionResponse response);

    List<ContributionResponse> findResponsesByOutboxStatus(OutboxStatus status);

    void updateResponseStatus(ContributionResponse response, OutboxStatus status);
}
