package demo.market.dataaccess.mapper;

import demo.market.dataaccess.entity.ComparisonEntity;
import demo.market.domain.entity.Comparison;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ComparisonDataAccessMapper {
    private final ProfitDataAccessMapper profitMapper;

    public ComparisonEntity toEntity(final Comparison comparison) {
        return ComparisonEntity.builder().id(comparison.comparisonId()).updateId(comparison.updateId())
                .itemIds(comparison.itemIds()).createdAt(comparison.createdAt()).status(comparison.resolvedStatus())
                .profits(comparison.profits().stream().map(profitMapper::toEntity).toList())
                .failureMessages(comparison.failureMessages()).build();
    }

    public Comparison toDomain(final ComparisonEntity entity) {
        return Comparison.builder().id(entity.id()).updateId(entity.updateId()).itemIds(entity.itemIds())
                .createdAt(entity.createdAt()).status(entity.status())
                .profits(entity.profits().stream().map(profitMapper::toDomain).toList())
                .failureMessages(entity.failureMessages()).build();
    }
}
