package demo.market.dataaccess.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.market.dataaccess.entity.ComparisonEntity;
import demo.market.domain.entity.Comparison;
import demo.market.domain.valueobject.ComparisonId;
import demo.market.domain.valueobject.UpdateId;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ComparisonDataAccessMapper {
    private final ProfitDataAccessMapper profitMapper;

    public ComparisonEntity toEntity(final Comparison comparison) {
        return ComparisonEntity.builder().id(comparison.comparisonId().value()).updateId(comparison.updateId().value())
                .itemIds(comparison.itemIds().stream().map(ItemId::value).toList())
                .createdAt(comparison.createdAt()).status(comparison.resolvedStatus())
                .profits(comparison.profits().stream().map(profitMapper::toEntity).toList())
                .failureMessages(comparison.failureMessages()).build();
    }

    public Comparison toDomain(final ComparisonEntity entity) {
        return Comparison.builder().id(new ComparisonId(entity.id())).updateId(new UpdateId(entity.updateId()))
                .itemIds(entity.itemIds().stream().map(ItemId::new).toList())
                .createdAt(entity.createdAt()).status(entity.status())
                .profits(entity.profits().stream().map(profitMapper::toDomain).toList())
                .failureMessages(entity.failureMessages()).build();
    }
}
