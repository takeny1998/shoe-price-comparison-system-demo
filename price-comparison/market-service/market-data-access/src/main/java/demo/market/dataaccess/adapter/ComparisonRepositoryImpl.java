package demo.market.dataaccess.adapter;

import demo.market.application.ports.output.repository.ComparisonRepository;
import demo.market.dataaccess.entity.ComparisonEntity;
import demo.market.dataaccess.mapper.ComparisonDataAccessMapper;
import demo.market.domain.entity.Comparison;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ComparisonRepositoryImpl implements ComparisonRepository {
    private final MarketMemoryTransaction transaction;
    private final ComparisonDataAccessMapper mapper;

    @Override
    public void save(final Comparison comparison) {
        final ComparisonEntity entity = mapper.toEntity(comparison);
        transaction.writableState().comparisons().put(entity.id(), entity);
    }
}
