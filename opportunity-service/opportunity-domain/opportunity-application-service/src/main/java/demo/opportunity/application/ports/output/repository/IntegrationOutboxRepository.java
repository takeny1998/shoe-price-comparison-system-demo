package demo.opportunity.application.ports.output.repository;

import demo.outbox.OutboxStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.common.domain.valueobject.ContributionStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationOutboxRepository {
    Optional<ContributionResponse> findResponse(UUID sagaId, boolean cancellation);

    void queueResponse(ContributionResponse response);

    void saveResponse(ContributionResponse response);

    List<ContributionResponse> findResponsesByOutboxStatus(OutboxStatus status);

    void updateResponseStatus(ContributionResponse response, OutboxStatus status);

    record ContributionResponse(UUID messageId, UUID flowId, UUID sagaId, IntegrationId integrationId, ContributionId contributionId,
                                ContributionStatus status, List<String> failures) {
        public ContributionResponse {
            failures = List.copyOf(failures);
        }
    }
}
