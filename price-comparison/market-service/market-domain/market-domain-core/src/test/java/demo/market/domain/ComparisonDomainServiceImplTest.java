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
        return price(id, type, value, active, expiry, type.name());
    }

    private Item price(ItemId id, TradeType type, int value, boolean active, Instant expiry, String market) {
        return Item.builder().id(new MarketItemId(UUID.randomUUID())).itemId(id).productId(new ProductId(UUID.randomUUID()))
                .updateId(new UpdateId(UUID.randomUUID())).marketCode(market).tradeType(type)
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

    @Test
    void pairsEveryMarketOnlyWithinTheSameItemAfterIdentificationChanges() {
        var oldKey = new ItemId(UUID.randomUUID());
        var sellOnly = new ItemId(UUID.randomUUID());
        var future = now.plusSeconds(1);
        var prices = List.of(
                price(key, TradeType.BUYING, 100, true, future, "구매1"),
                price(oldKey, TradeType.BUYING, 80, true, future, "구매2"),
                price(key, TradeType.BUYING, 120, true, future, "구매3"),
                price(new ItemId(key.value()), TradeType.SELLING, 150, true, future, "판매1"),
                price(sellOnly, TradeType.SELLING, 200, true, future, "판매2"),
                price(oldKey, TradeType.SELLING, 140, true, future, "판매3"),
                price(key, TradeType.SELLING, 130, true, future, "판매4"));

        var profits = service.compare(round(List.of(key, oldKey, sellOnly)), prices).comparison().profits();

        assertEquals(List.of("구매1", "구매3", "구매2", "구매1", "구매3"),
                profits.stream().map(profit -> profit.buyingMarketCode()).toList());
        assertEquals(List.of("판매1", "판매1", "판매3", "판매4", "판매4"),
                profits.stream().map(profit -> profit.sellingMarketCode()).toList());
        assertEquals(List.of(key, key, oldKey, key, key),
                profits.stream().map(profit -> profit.itemId()).toList());
    }
}
