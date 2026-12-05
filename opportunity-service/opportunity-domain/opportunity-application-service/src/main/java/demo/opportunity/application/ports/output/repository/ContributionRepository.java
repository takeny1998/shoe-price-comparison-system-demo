package demo.opportunity.application.ports.output.repository;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Contribution;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ContributionRepository {
    Optional<Contribution> byIntegration(IntegrationId integrationId);
    List<Contribution> inMarketOrder(ProductMarketId market);
    boolean matchesSaga(IntegrationId integrationId, UUID sagaId);
}
