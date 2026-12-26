package demo.market.domain;

import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.TradeType;
import demo.market.domain.entity.Item;
import demo.market.domain.entity.Profit;
import demo.market.domain.valueobject.ProfitId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public final class MarketDomainServiceImpl implements MarketDomainService {
    @Override
    public List<Profit> releaseProfits(final List<Item> current, final Instant evaluatedAt) {
        final List<Profit> profits = new ArrayList<>();
        final List<Item> buying = new ArrayList<>();
        final List<Item> selling = new ArrayList<>();
        for (final Item item : current) {
            if (!item.active() || !item.validUntil().isAfter(evaluatedAt)) {
                continue;
            }
            if (item.tradeType() == TradeType.BUYING) {
                buying.add(item);
            } else {
                selling.add(item);
            }
        }
        for (final Item sell : selling) {
            for (final Item buy : buying) {
                if (!sell.itemId().equals(buy.itemId())) {
                    continue;
                }
                final Money amount = sell.price().subtract(buy.price());
                if (amount.isPositive()) {
                    profits.add(Profit.builder().id(new ProfitId(UUID.randomUUID())).entryId(sell.itemId())
                            .sellingMarketCode(sell.marketCode()).buyingMarketCode(buy.marketCode())
                            .sellingProductId(sell.productId()).buyingProductId(buy.productId())
                            .sellingUpdateId(sell.updateId()).buyingUpdateId(buy.updateId())
                            .sellingPrice(sell.price()).buyingPrice(buy.price()).amount(amount).createdAt(evaluatedAt).build());
                }
            }
        }
        return profits;
    }
}
