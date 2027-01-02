package demo.market.dataaccess.update.mapper;

import static org.junit.jupiter.api.Assertions.*;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.market.domain.UpdateDomainServiceImpl;
import demo.market.domain.entity.Item;
import demo.market.domain.entity.ItemHistory;
import demo.market.domain.entity.Update;
import demo.market.domain.valueobject.UpdateItem;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

class UpdateDataAccessMapperTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final ItemId itemId = new ItemId(UUID.randomUUID());
    private final ProductId product = new ProductId(UUID.randomUUID());
    private final UpdateDomainServiceImpl service = new UpdateDomainServiceImpl(clock);

    private Update change(long revision, int price) {
        return Update.builder()
                .productId(product)
                .replacementId(new ReplacementId(UUID.randomUUID()))
                .revision(revision)
                .marketCode("구매")
                .period(new PriceValidityPeriod(now.minusSeconds(10 - revision), now.plusSeconds(60 + revision)))
                .item(
                        UpdateItem.builder()
                                .itemId(itemId)
                                .tradeType(TradeType.BUYING)
                                .price(new Money(BigDecimal.valueOf(price)))
                                .build())
                .histories(List.of())
                .failureMessages(List.of())
                .build();
    }

    @Test
    void preservesHistoryIdentityAlongsideLatestPrice() {
        List<Item> items = service.createUpdate(change(1, 100), List.of()).changedItems();
        Update latest = change(2, 110);
        service.createUpdate(latest, items);
        service.confirmUpdate(latest);
        UpdateDataAccessMapper mapper = new UpdateDataAccessMapper();
        Update restored = mapper.toDomain(mapper.toEntity(latest));
        assertEquals(latest.updateId(), restored.updateId());
        assertEquals(latest.confirmedAt(), restored.confirmedAt());
        assertEquals(latest.item(), restored.item());
        assertEquals(1, restored.histories().size());
        ItemHistory before = latest.histories().getFirst();
        ItemHistory after = restored.histories().getFirst();
        assertEquals(before.id(), after.id());
        assertEquals(before.previousUpdateId(), after.previousUpdateId());
        assertEquals(before.itemId(), after.itemId());
        assertEquals(before.price(), after.price());
        assertEquals(before.revision(), after.revision());
        assertEquals(before.active(), after.active());
        assertEquals(before.period().collectedAt(), after.period().collectedAt());
        assertEquals(before.period().validUntil(), after.period().validUntil());
        assertEquals(latest.replacementId(), restored.replacementId());
        assertEquals(latest.productId(), restored.productId());
        assertEquals(latest.revision(), restored.revision());
        assertEquals(latest.marketCode(), restored.marketCode());
        assertEquals(latest.period().collectedAt(), restored.period().collectedAt());
        assertEquals(latest.period().validUntil(), restored.period().validUntil());
    }
}
