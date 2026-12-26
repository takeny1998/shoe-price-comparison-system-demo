package demo.market.dataaccess.mapper;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.TradeType;
import demo.market.domain.UpdateDomainServiceImpl;
import demo.market.domain.entity.Update;
import demo.market.domain.valueobject.UpdateItem;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UpdateDataAccessMapperTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final ItemId itemId = new ItemId(UUID.randomUUID());
    private final ProductId product = new ProductId(UUID.randomUUID());
    private final UpdateDomainServiceImpl service = new UpdateDomainServiceImpl(clock);

    private Update change(long revision, int price) {
        return Update.builder().productId(product).replacementId(new ReplacementId(UUID.randomUUID()))
                .revision(revision).marketCode("구매").collectedAt(now.minusSeconds(10)).validUntil(now.plusSeconds(60))
                .item(new UpdateItem(itemId, TradeType.BUYING, new Money(BigDecimal.valueOf(price))))
                .histories(List.of()).failureMessages(List.of()).build();
    }

    @Test
    void preservesHistoryIdentityAlongsideLatestPrice() {
        var items = service.createUpdate(change(1, 100), List.of()).changedItems();
        var latest = change(2, 110);
        service.createUpdate(latest, items);
        service.confirmUpdate(latest);
        var mapper = new UpdateDataAccessMapper();
        var restored = mapper.toDomain(mapper.toEntity(latest));
        assertEquals(latest.updateId(), restored.updateId());
        assertEquals(latest.confirmedAt(), restored.confirmedAt());
        assertEquals(latest.item(), restored.item());
        assertEquals(1, restored.histories().size());
        var before = latest.histories().getFirst();
        var after = restored.histories().getFirst();
        assertEquals(before.id(), after.id());
        assertEquals(before.previousUpdateId(), after.previousUpdateId());
        assertEquals(before.itemId(), after.itemId());
        assertEquals(before.price(), after.price());
        assertEquals(before.revision(), after.revision());
        assertEquals(before.active(), after.active());
    }
}
