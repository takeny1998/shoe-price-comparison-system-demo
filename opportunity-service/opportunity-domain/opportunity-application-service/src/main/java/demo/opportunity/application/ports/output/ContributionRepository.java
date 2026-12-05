package demo.opportunity.application.ports.output;

import demo.common.domain.IntegrationId;
import demo.opportunity.domain.entity.Contribution;
import java.util.Optional;

public interface ContributionRepository {
    Optional<Contribution> findByIntegrationId(IntegrationId id);
}
