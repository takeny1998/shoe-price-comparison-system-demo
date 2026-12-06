package demo.opportunity.application.ports.input;

import demo.common.domain.IntegrationId;
import demo.opportunity.domain.valueobject.ContributionStatus;
import java.util.Optional;

public interface ContributionQueryHandler {
    Optional<ContributionStatus> findStatus(IntegrationId id);
}
