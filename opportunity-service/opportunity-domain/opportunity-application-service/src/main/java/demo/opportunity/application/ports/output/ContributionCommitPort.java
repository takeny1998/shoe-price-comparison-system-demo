package demo.opportunity.application.ports.output;

import demo.common.domain.IntegrationId;
import demo.opportunity.domain.ContributionDomainService.ContributionEvent;
import demo.opportunity.domain.valueobject.ContributionId;
import demo.opportunity.domain.valueobject.ContributionStatus;
import java.util.List;
import java.util.UUID;

public interface ContributionCommitPort {
    boolean replayResponse(UUID sagaId, boolean cancellation);

    void commit(ContributionEvent event, ContributionResponse response);

    List<ContributionResponse> pendingResponses();

    void markResponsePublished(ContributionResponse response);

    record ContributionResponse(UUID messageId, UUID flowId, UUID sagaId, IntegrationId integrationId, ContributionId contributionId,
                                ContributionStatus status, List<String> failures) {
        public ContributionResponse {
            failures = List.copyOf(failures);
        }
    }
}
