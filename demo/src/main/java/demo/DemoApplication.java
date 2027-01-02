package demo;

import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionReceipt;
import demo.collection.application.ports.input.service.CollectionApplicationService.UpdateItemCommand;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.TradeType;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.market.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;

import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class DemoApplication {
    public static void main(final String[] args) throws java.io.IOException {
        if (args.length == 1 && args[0].equals("cases")) {
            UseCases.runAll(System.out);
            return;
        }
        if (args.length == 1 && args[0].matches("[1-" + UseCases.COUNT + "]")) {
            UseCases.run(Integer.parseInt(args[0]), System.out);
            return;
        }
        if (args.length > 0 && args[0].equals("integrated")) {
            IntegratedWalkthrough.run(args, System.out);
            return;
        }
        if (args.length == 1 && args[0].equals("notebook")) {
            NotebookCommands.run(System.in, System.out);
            return;
        }
        if (args.length > 0 && args[0].equals("member")) {
            demo.notification.demo.DemoApplication.main(args);
            return;
        }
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
            final CollectionCommand buying =
                    CollectionCommand.builder()
                            .flowId(UUID.randomUUID())
                            .collectionId(new CollectionId(UUID.randomUUID()))
                            .marketCode("BUY-A")
                            .marketProductCode("001")
                            .tradeType(TradeType.BUYING)
                            .price(new BigDecimal("100000"))
                            .collectedAt(collectedAt)
                            .validUntil(validUntil)
                            .build();
            final CollectionCommand selling =
                    CollectionCommand.builder()
                            .flowId(UUID.randomUUID())
                            .collectionId(new CollectionId(UUID.randomUUID()))
                            .marketCode("SELL-B")
                            .marketProductCode("001")
                            .tradeType(TradeType.SELLING)
                            .price(new BigDecimal("150000"))
                            .collectedAt(collectedAt)
                            .validUntil(validUntil)
                            .build();

            final CollectionReceipt collectedBuying = demo.collection().collect(buying);
            demo.collection()
                    .updateItem(
                            UpdateItemCommand.builder()
                                    .flowId(buying.flowId())
                                    .collectionId(collectedBuying.collectionId())
                                    .itemId(itemId)
                                    .build());
            demo.drainMessages();
            final ProfitQuery query = new ProfitQuery(itemId);
            System.out.printf("구매 시장만 확정했을 때 공개 결과 %d건%n", demo.profits().find(query).size());

            final CollectionReceipt collectedSelling = demo.collection().collect(selling);
            demo.collection()
                    .updateItem(
                            UpdateItemCommand.builder()
                                    .flowId(selling.flowId())
                                    .collectionId(collectedSelling.collectionId())
                                    .itemId(itemId)
                                    .build());
            demo.drainMessages();
            for (final ProfitFindResult profit : demo.profits().find(query)) {
                System.out.printf("공개 차액 %s원%n", profit.amount().amount());
            }
        }
    }
}
