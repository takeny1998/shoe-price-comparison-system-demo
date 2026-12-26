package demo.market.dataaccess.adapter;

import demo.market.application.ports.output.repository.ProfitRepository;
import demo.market.dataaccess.repository.ComparisonJpaRepository;
import demo.market.dataaccess.mapper.ComparisonDataAccessMapper;
import demo.market.domain.entity.Comparison;
import demo.common.domain.valueobject.ItemId;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProfitRepositoryImpl implements ProfitRepository {
    private final ComparisonJpaRepository repository;
    private final ComparisonDataAccessMapper mapper;
    @Override
    public List<Comparison> findAll(final ItemId itemId) {
        return repository.findAllByItemId(itemId.value()).stream().map(mapper::toDomain).toList();
    }
}
