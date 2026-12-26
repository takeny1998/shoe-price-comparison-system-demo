package demo.market.domain;

import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.TradeType;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.Item;
import demo.market.domain.entity.Profit;
import demo.market.domain.event.ComparisonCompletedEvent;
import demo.market.domain.event.ComparisonEvent;
import demo.market.domain.event.ComparisonFailedEvent;
import demo.market.domain.valueobject.ComparisonStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ComparisonDomainServiceImpl implements ComparisonDomainService {
    private final Clock clock;

    @Override
    public ComparisonEvent compare(final Comparison comparison, final List<Item> current) {
        final Instant now = clock.instant();
        final List<String> failures = comparison.validate();
        if (!failures.isEmpty()) {
            return ComparisonFailedEvent.builder().comparison(comparison).createdAt(now).failureMessages(failures).build();
        }
        comparison.initialize(now);
        final List<Item> buying = new ArrayList<>();
        final List<Item> selling = new ArrayList<>();
        for (final Item item : current) {
            if (!item.active() || !item.validUntil().isAfter(now)) {
                continue;
            }
            if (item.tradeType() == TradeType.BUYING) {
                buying.add(item);
            } else {
                selling.add(item);
            }
        }
        final List<Profit> profits = new ArrayList<>();
        for (final Item sell : selling) {
            for (final Item buy : buying) {
                if (!sell.itemId().equals(buy.itemId())) {
                    continue;
                }
                final Money amount = sell.price().subtract(buy.price());
                if (amount.isPositive()) {
                    profits.add(comparison.constructProfit(buy, sell, amount));
                }
            }
        }
        comparison.updateProfits(profits);
        comparison.updateStatus(ComparisonStatus.COMPLETED);
        return ComparisonCompletedEvent.builder().comparison(comparison).createdAt(now).build();
    }
}
