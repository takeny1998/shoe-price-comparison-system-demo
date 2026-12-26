package demo.market.dataaccess.adapter;

import demo.common.domain.valueobject.ItemId;
import demo.market.application.ports.output.repository.ProfitRepository;
import demo.market.dataaccess.mapper.ProfitDataAccessMapper;
import demo.market.domain.entity.Profit;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitRepositoryImpl implements ProfitRepository {
    private final MarketMemoryTransaction transaction;
    private final ProfitDataAccessMapper profitMapper;

    @Override
    public List<Profit> findAll(final ItemId entryId) {
        return transaction.state().profits().values().stream().filter(profit -> profit.entryId().equals(entryId))
                .map(profitMapper::toDomain).toList();
    }

    @Override
    public void saveProfits(final List<Profit> profits) {
        final MarketMemoryTransaction.State state = transaction.writableState();
        for (final Profit profit : profits) {
            state.profits().put(profit.id(), profitMapper.toEntity(profit));
        }
    }
}
