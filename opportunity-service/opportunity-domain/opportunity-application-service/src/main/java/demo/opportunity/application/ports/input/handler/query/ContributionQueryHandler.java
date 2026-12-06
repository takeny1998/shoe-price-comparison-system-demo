package demo.opportunity.application.ports.input.handler.query;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ContributionStatus;
import java.util.Optional;

public interface ContributionQueryHandler {
    Optional<ContributionStatus> findStatus(IntegrationId id);
}
