package demo.opportunity.dataaccess.adapter;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.opportunity.application.ports.output.repository.ProfitRepository;
import demo.opportunity.dataaccess.mapper.ProfitDataAccessMapper;
import demo.opportunity.domain.entity.Profit;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitRepositoryImpl implements ProfitRepository {
    private final OpportunityMemoryTransaction transaction;
    private final ProfitDataAccessMapper profitMapper;

    @Override
    public List<Profit> findAll(final CatalogEntryId entryId) {
        return transaction.state().profits().values().stream().filter(profit -> profit.entryId().equals(entryId))
                .map(profitMapper::toDomain).toList();
    }

    @Override
    public void saveProfits(final List<Profit> profits) {
        final OpportunityMemoryTransaction.State state = transaction.writableState();
        for (final Profit profit : profits) {
            state.profits().put(profit.id(), profitMapper.toSnapshot(profit));
        }
    }
}
