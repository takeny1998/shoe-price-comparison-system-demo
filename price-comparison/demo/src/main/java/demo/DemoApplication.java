package demo;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitFindResult;
import demo.opportunity.application.ports.input.handler.query.ProfitQueryHandler.ProfitQuery;
import demo.product.application.ports.input.message.listener.ProductMessageListener.ReintegrationRequest;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionReceipt;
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
        final Instant observedAt = Instant.parse("2026-12-05T00:00:00Z");
        final Instant validUntil = observedAt.plus(Duration.ofDays(1));
        final Instant processedAt = observedAt.plusSeconds(60);
        final CatalogEntryId itemId = new CatalogEntryId(UUID.randomUUID());

        try (final DemoRuntime demo = new DemoConfiguration().start(
                Clock.fixed(processedAt, ZoneOffset.UTC),
                response -> System.out.printf("교체 생성 응답: %s%n", response.status()))) {
            final CollectionCommand buying = new CollectionCommand(UUID.randomUUID(),
                    new ObservationId(UUID.randomUUID()), new ProductMarketId("BUY-A", "001"),
                    TradeType.BUYING, new Money(new BigDecimal("100000")), observedAt, validUntil);
            final CollectionCommand selling = new CollectionCommand(UUID.randomUUID(),
                    new ObservationId(UUID.randomUUID()), new ProductMarketId("SELL-B", "001"),
                    TradeType.SELLING, new Money(new BigDecimal("150000")), observedAt, validUntil);

            final CollectionReceipt collectedBuying = demo.product().collect(buying);
            demo.productMessages().onReintegrationRequest(ReintegrationRequest.builder()
                    .flowId(buying.flowId())
                    .productId(collectedBuying.productId())
                    .observationId(collectedBuying.observationId())
                    .catalogEntryId(itemId)
                    .changedAt(processedAt)
                    .build());
            demo.drainMessages();
            final ProfitQuery query = new ProfitQuery(itemId);
            System.out.printf("구매 시장만 확정했을 때 공개 결과 %d건%n", demo.profits().find(query).size());

            final CollectionReceipt collectedSelling = demo.product().collect(selling);
            demo.productMessages().onReintegrationRequest(ReintegrationRequest.builder()
                    .flowId(selling.flowId())
                    .productId(collectedSelling.productId())
                    .observationId(collectedSelling.observationId())
                    .catalogEntryId(itemId)
                    .changedAt(processedAt)
                    .build());
            demo.drainMessages();
            if (!demo.bus().failed().isEmpty()) {
                throw new IllegalStateException("합성 메시지 처리 실패", demo.bus().failed().getFirst().cause());
            }
            for (final ProfitFindResult profit : demo.profits().find(query)) {
                System.out.printf("공개 차액 %s원%n", profit.amount().amount());
            }
        }
    }
}
