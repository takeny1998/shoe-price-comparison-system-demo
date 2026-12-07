package demo.opportunity.dataaccess.adapter;

import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.application.ports.output.repository.ContributionRepository;
import demo.opportunity.dataaccess.mapper.ContributionDataAccessMapper;
import demo.opportunity.domain.entity.Contribution;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ContributionRepositoryImpl implements ContributionRepository {
    private final OpportunityMemoryTransaction transaction;
    private final ContributionDataAccessMapper contributionMapper = new ContributionDataAccessMapper();

    @Override
    public Optional<Contribution> findByIntegrationId(final IntegrationId id) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().contributions().get(id)).map(contributionMapper::toDomain);
        }
    }

    @Override
    public void save(final Contribution contribution) {
        synchronized (transaction) {
            transaction.state().contributions().put(contribution.integrationId(), contributionMapper.toSnapshot(contribution));
        }
    }
}
