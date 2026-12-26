package demo.market.dataaccess.adapter;

import demo.common.domain.valueobject.ItemId;
import demo.market.application.ports.output.repository.ProfitRepository;
import demo.market.dataaccess.mapper.ComparisonDataAccessMapper;
import demo.market.domain.entity.Comparison;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitRepositoryImpl implements ProfitRepository {
    private final MarketMemoryTransaction transaction;
    private final ComparisonDataAccessMapper mapper;

    @Override
    public List<Comparison> findAll(final ItemId itemId) {
        return transaction.state().comparisons().values().stream()
                .filter(comparison -> comparison.itemIds().contains(itemId)).map(mapper::toDomain).toList();
    }
}
