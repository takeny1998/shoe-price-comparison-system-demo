package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionReceipt;
import demo.collection.application.ports.input.service.CollectionApplicationService.UpdateItemCommand;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DemoApplication {
    public static void main(final String[] args) {
        if (args.length > 0) {
            int status = PriceWalkthrough.run(args, System.out);
            if (status != 0) System.exit(status);
            return;
        }
        final Instant collectedAt = Instant.parse("2026-12-05T00:00:00Z");
        final Instant validUntil = collectedAt.plus(Duration.ofDays(1));
        final Instant processedAt = collectedAt.plusSeconds(60);
        final ItemId itemId = new ItemId(UUID.randomUUID());

        try (final DemoRuntime demo = new DemoConfiguration().start(
                Clock.fixed(processedAt, ZoneOffset.UTC))) {
            final CollectionCommand buying = new CollectionCommand(UUID.randomUUID(),
                    new CollectionId(UUID.randomUUID()), new ProductMarketId("BUY-A", "001"),
                    TradeType.BUYING, new Money(new BigDecimal("100000")), collectedAt, validUntil);
            final CollectionCommand selling = new CollectionCommand(UUID.randomUUID(),
                    new CollectionId(UUID.randomUUID()), new ProductMarketId("SELL-B", "001"),
                    TradeType.SELLING, new Money(new BigDecimal("150000")), collectedAt, validUntil);

            final CollectionReceipt collectedBuying = demo.collection().collect(buying);
            demo.collection().updateItem(new UpdateItemCommand(buying.flowId(), collectedBuying.collectionId(), itemId));
            demo.drainMessages();
            final ProfitQuery query = new ProfitQuery(itemId);
            System.out.printf("구매 시장만 확정했을 때 공개 결과 %d건%n", demo.profits().find(query).size());

            final CollectionReceipt collectedSelling = demo.collection().collect(selling);
            demo.collection().updateItem(new UpdateItemCommand(selling.flowId(), collectedSelling.collectionId(), itemId));
            demo.drainMessages();
            if (!demo.bus().failed().isEmpty()) {
                throw demo.bus().failed().getFirst().cause();
            }
            for (final ProfitFindResult profit : demo.profits().find(query)) {
                System.out.printf("공개 차액 %s원%n", profit.amount().amount());
            }
        }
    }
}
