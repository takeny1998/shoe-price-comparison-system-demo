package demo.market.application.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.market.application.outbox.model.notification.ProfitFoundEventPayload;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Profit;
import demo.market.domain.entity.Update;

import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public final class ComparisonDataMapper {
    public Comparison toComparison(final Update update) {
        final Set<ItemId> affected = new LinkedHashSet<>();
        affected.add(update.item().itemId());
        for (final ItemHistory history : update.histories()) {
            affected.add(history.itemId());
        }

        return Comparison.builder()
                .updateId(update.updateId())
                .itemIds(List.copyOf(affected))
                .profits(List.of())
                .failureMessages(List.of())
                .build();
    }

    public ProfitFoundEventPayload toProfitFoundEventPayload(final Profit profit) {
        return ProfitFoundEventPayload.builder()
                .profitId(profit.id().value())
                .buyingPrice(profit.buyingPrice().amount())
                .sellingPrice(profit.sellingPrice().amount())
                .build();
    }
}
