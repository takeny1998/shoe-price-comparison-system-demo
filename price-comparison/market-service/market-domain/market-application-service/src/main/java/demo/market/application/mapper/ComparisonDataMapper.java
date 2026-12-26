package demo.market.application.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.Update;
import java.util.List;

public final class ComparisonDataMapper {
    public Comparison toComparison(final Update update, final List<ItemId> itemIds) {
        return Comparison.builder().updateId(update.updateId()).itemIds(itemIds)
                .profits(List.of()).failureMessages(List.of()).build();
    }
}
