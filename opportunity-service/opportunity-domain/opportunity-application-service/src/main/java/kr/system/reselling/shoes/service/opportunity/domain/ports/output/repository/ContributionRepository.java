package kr.system.reselling.shoes.service.opportunity.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;

import java.util.Optional;
import java.util.List;

public interface ContributionRepository {

    Optional<Contribution> findByIntegrationId(@NonNull IntegrationId integrationId);

    List<ArticleVariant> findReleaseVariants(@NonNull IntegrationId integrationId);

    List<ArticleVariant> findCompensationVariants(@NonNull IntegrationId integrationId);

    Optional<Contribution> findByIntegrationIdForUpdate(@NonNull IntegrationId integrationId);

    Contribution save(@NonNull Contribution contribution);

    void delete(@NonNull Contribution contribution);
}
