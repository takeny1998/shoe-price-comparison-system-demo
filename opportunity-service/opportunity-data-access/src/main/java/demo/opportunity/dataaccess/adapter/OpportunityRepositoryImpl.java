package demo.opportunity.dataaccess.adapter;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.application.ports.output.repository.OpportunityRepository;
import demo.opportunity.dataaccess.mapper.OpportunityDataAccessMapper;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OpportunityRepositoryImpl implements OpportunityRepository {
    private final OpportunityMemoryTransaction transaction;
    private final OpportunityDataAccessMapper opportunityMapper = new OpportunityDataAccessMapper();

    @Override
    public List<Opportunity> findAllByMarket(final ProductMarketId marketId) {
        synchronized (transaction) {
            return transaction.state().opportunities().values().stream().filter(snapshot -> snapshot.marketId().equals(marketId))
                    .map(opportunityMapper::toDomain).toList();
        }
    }

    @Override
    public List<Opportunity> findAllByCatalogEntries(final List<CatalogEntryId> entryIds) {
        synchronized (transaction) {
            return transaction.state().opportunities().values().stream().filter(snapshot -> entryIds.contains(snapshot.entryId()))
                    .map(opportunityMapper::toDomain).toList();
        }
    }

    @Override
    public List<Opportunity> findAllByIds(final List<OpportunityId> opportunityIds) {
        synchronized (transaction) {
            return opportunityIds.stream().map(transaction.state().opportunities()::get).filter(java.util.Objects::nonNull)
                    .map(opportunityMapper::toDomain).toList();
        }
    }

    @Override
    public void saveOpportunities(final List<Opportunity> opportunities) {
        synchronized (transaction) {
            for (final Opportunity opportunity : opportunities) {
                transaction.state().opportunities().put(opportunity.id(), opportunityMapper.toSnapshot(opportunity));
            }
        }
    }
}
