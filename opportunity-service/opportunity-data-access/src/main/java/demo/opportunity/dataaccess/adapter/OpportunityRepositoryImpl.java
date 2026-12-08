package demo.opportunity.dataaccess.adapter;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.ports.output.repository.OpportunityRepository;
import demo.opportunity.dataaccess.entity.OpportunityEntity;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityRepositoryImpl implements OpportunityRepository {
    private final OpportunityMemoryTransaction transaction;
    private final OpportunityDataAccessMapper opportunityMapper;

    @Override
    public List<Opportunity> findAllByMarket(final ProductMarketId marketId) {
        return transaction.state().opportunities().values().stream().filter(entity -> entity.marketId().equals(marketId))
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public List<Opportunity> findAllByCatalogEntries(final List<CatalogEntryId> entryIds) {
        return transaction.state().opportunities().values().stream().filter(entity -> entryIds.contains(entity.entryId()))
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public List<Opportunity> findAllByIds(final List<OpportunityId> opportunityIds) {
        return opportunityIds.stream().map(transaction.state().opportunities()::get).filter(java.util.Objects::nonNull)
                .map(opportunityMapper::toDomain).toList();
    }

    @Override
    public void saveOpportunities(final List<Opportunity> opportunities) {
        for (final Opportunity opportunity : opportunities) {
            final OpportunityEntity entity = opportunityMapper.toEntity(opportunity);
            transaction.writableState().opportunities().put(entity.id(), entity);
        }
    }
}
