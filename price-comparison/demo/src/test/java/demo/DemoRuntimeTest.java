package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DemoRuntimeTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);

    @Test
    void runsBothMarketsAndPublishesTheOriginalPrices() {
        try (var demo = new DemoConfiguration().start(clock)) {
            var item = new ItemId(UUID.randomUUID());
            var query = new ProfitQueryHandler.ProfitQuery(item);
            for (var type : List.of(TradeType.BUYING, TradeType.SELLING)) {
                var buying = type == TradeType.BUYING;
                var cmd = new CollectionApplicationService.CollectionCommand(UUID.randomUUID(),
                        new CollectionId(UUID.randomUUID()), new ProductMarketId(buying ? "구매" : "판매", "001"),
                        type, new Money(BigDecimal.valueOf(buying ? 100000 : 150000)), now, now.plusSeconds(30));
                var receipt = demo.collection().collect(cmd);
                demo.collection().updateItem(new CollectionApplicationService.UpdateItemCommand(
                        cmd.flowId(), receipt.collectionId(), item));
                demo.drainMessages();
                assertTrue(demo.bus().failed().isEmpty());
                if (buying) assertTrue(demo.profits().find(query).isEmpty());
            }
            var results = demo.profits().find(query);
            assertEquals(1, results.size());
            var profit = results.getFirst();
            assertEquals("구매", profit.buyingMarketCode());
            assertEquals("판매", profit.sellingMarketCode());
            assertEquals(new Money(BigDecimal.valueOf(100000)), profit.buyingPrice());
            assertEquals(new Money(BigDecimal.valueOf(150000)), profit.sellingPrice());
            assertEquals(new Money(BigDecimal.valueOf(50000)), profit.amount());
        }
    }
}
