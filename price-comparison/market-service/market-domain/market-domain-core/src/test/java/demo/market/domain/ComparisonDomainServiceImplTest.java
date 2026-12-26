package demo.market.domain;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.market.domain.entity.Comparison;
import demo.market.domain.entity.Item;
import demo.market.domain.event.ComparisonCompletedEvent;
import demo.market.domain.event.ComparisonFailedEvent;
import demo.market.domain.valueobject.ComparisonStatus;
import demo.market.domain.valueobject.MarketItemId;
import demo.market.domain.valueobject.UpdateId;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ComparisonDomainServiceImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final ComparisonDomainServiceImpl service = new ComparisonDomainServiceImpl(clock);
    private final ItemId key = new ItemId(UUID.randomUUID());
    private final UpdateId trigger = new UpdateId(UUID.randomUUID());

    private Item price(ItemId id, TradeType type, int value, boolean active, Instant expiry) {
        return Item.builder().id(new MarketItemId(UUID.randomUUID())).itemId(id).productId(new ProductId(UUID.randomUUID()))
                .updateId(new UpdateId(UUID.randomUUID())).marketCode(type.name()).tradeType(type)
                .collectedAt(now.minusSeconds(5)).validUntil(expiry).active(active)
                .price(new Money(BigDecimal.valueOf(value))).build();
    }

    private Comparison round(List<ItemId> keys) {
        return Comparison.builder().updateId(trigger).itemIds(keys).profits(List.of()).failureMessages(List.of()).build();
    }

    @Test
    void onlyProfitableActiveUnexpiredPairsWithTheSameKeyContribute() {
        var future = now.plusSeconds(1);
        var buy = price(key, TradeType.BUYING, 100, true, future);
        var sell = price(key, TradeType.SELLING, 150, true, future);
        var event = service.compare(round(List.of(key)), List.of(buy, sell,
                price(key, TradeType.SELLING, 200, false, future),
                price(key, TradeType.SELLING, 190, true, now),
                price(new ItemId(UUID.randomUUID()), TradeType.SELLING, 210, true, future),
                price(key, TradeType.SELLING, 100, true, future),
                price(key, TradeType.SELLING, 90, true, future)));
        var profits = event.comparison().profits();
        assertEquals(1, profits.size());
        var profit = profits.getFirst();
        assertEquals(new Money(BigDecimal.valueOf(50)), profit.amount());
        assertEquals(buy.updateId(), profit.buyingUpdateId());
        assertEquals(sell.updateId(), profit.sellingUpdateId());
        assertEquals(buy.marketCode(), profit.buyingMarketCode());
        assertEquals(sell.marketCode(), profit.sellingMarketCode());
    }

    @Test
    void distinguishesMissingTargetsFromNoProfit() {
        var invalid = round(List.of());
        assertInstanceOf(ComparisonFailedEvent.class, service.compare(invalid, List.of()));
        assertNull(invalid.id());
        var empty = round(List.of(key));
        assertInstanceOf(ComparisonCompletedEvent.class, service.compare(empty, List.of()));
        assertEquals(ComparisonStatus.COMPLETED, empty.resolvedStatus());
        assertTrue(empty.profits().isEmpty());
    }
}
