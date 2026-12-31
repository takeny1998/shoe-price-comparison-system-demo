package demo.market.domain;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.TradeType;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.Item;
import demo.market.domain.entity.Profit;
import demo.market.domain.event.ComparisonCompletedEvent;
import demo.market.domain.event.ComparisonEvent;
import demo.market.domain.event.ComparisonFailedEvent;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public final class ComparisonDomainServiceImpl implements ComparisonDomainService {
    private final Clock clock;

    @Override
    public ComparisonEvent compare(final Comparison comparison, final List<Item> current) {
        final Instant now = clock.instant();
        final List<String> failures = comparison.validate();
        if (!failures.isEmpty()) {
            return ComparisonFailedEvent.builder()
                    .comparison(comparison)
                    .createdAt(now)
                    .failureMessages(failures)
                    .build();
        }

        comparison.initialize(now);
        final Map<ItemId, List<Item>> buyingByItemId = new HashMap<>();
        final List<Item> selling = new ArrayList<>();
        for (final Item item : current) {
            if (!item.active() || item.period().isExpiredAt(now)) {
                continue;
            }

            if (item.tradeType() == TradeType.BUYING) {
                buyingByItemId.computeIfAbsent(item.itemId(), id -> new ArrayList<>()).add(item);
            } else {
                selling.add(item);
            }
        }

        final List<Profit> profits = new ArrayList<>();
        for (final Item sell : selling) {
            for (final Item buy : buyingByItemId.getOrDefault(sell.itemId(), List.of())) {
                final Money amount = sell.price().subtract(buy.price());
                if (amount.isPositive()) {
                    profits.add(comparison.constructProfit(buy, sell, amount));
                }
            }
        }

        comparison.complete(profits);
        return ComparisonCompletedEvent.builder().comparison(comparison).createdAt(now).build();
    }
}
