package demo.market.dataaccess.comparison.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.market.dataaccess.comparison.entity.ComparisonEntity;
import demo.market.dataaccess.comparison.entity.ProfitEntity;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.Profit;
import demo.market.domain.valueobject.ComparisonId;
import demo.market.domain.valueobject.UpdateId;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class ComparisonDataAccessMapper {
    private final ProfitDataAccessMapper profitMapper;

    public ComparisonEntity toEntity(final Comparison comparison) {
        final List<UUID> itemIds = comparison.itemIds()
                .stream()
                .map(ItemId::value)
                .toList();
        final List<ProfitEntity> profits = comparison.profits()
                .stream()
                .map(profitMapper::toEntity)
                .toList();

        return ComparisonEntity.builder().id(comparison.comparisonId().value()).updateId(comparison.updateId().value())
                .itemIds(itemIds)
                .createdAt(comparison.createdAt()).status(comparison.resolvedStatus())
                .profits(profits)
                .failureMessages(comparison.failureMessages()).build();
    }

    public Comparison toDomain(final ComparisonEntity entity) {
        final List<ItemId> itemIds = entity.itemIds()
                .stream()
                .map(ItemId::new)
                .toList();
        final List<Profit> profits = entity.profits()
                .stream()
                .map(profitMapper::toDomain)
                .toList();

        return Comparison.builder().id(new ComparisonId(entity.id())).updateId(new UpdateId(entity.updateId()))
                .itemIds(itemIds)
                .createdAt(entity.createdAt()).status(entity.status())
                .profits(profits)
                .failureMessages(entity.failureMessages()).build();
    }
}
