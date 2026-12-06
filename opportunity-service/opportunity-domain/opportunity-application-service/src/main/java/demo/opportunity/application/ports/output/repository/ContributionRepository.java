package demo.opportunity.application.ports.output.repository;

import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.domain.entity.Contribution;
import java.util.Optional;

public interface ContributionRepository {
    void save(Contribution contribution);

    Optional<Contribution> findByIntegrationId(IntegrationId id);
}
