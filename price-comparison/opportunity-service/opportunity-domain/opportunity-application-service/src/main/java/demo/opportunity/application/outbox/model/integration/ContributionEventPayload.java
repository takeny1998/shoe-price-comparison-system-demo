package demo.opportunity.application.outbox.model.integration;

import demo.common.domain.valueobject.ContributionStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.domain.valueobject.ContributionId;
import java.util.List;
import lombok.Builder;

@Builder
public record ContributionEventPayload(IntegrationId integrationId, ContributionId contributionId,
                                ContributionStatus status, List<String> failures) {
    public ContributionEventPayload {
        failures = List.copyOf(failures);
    }
}
