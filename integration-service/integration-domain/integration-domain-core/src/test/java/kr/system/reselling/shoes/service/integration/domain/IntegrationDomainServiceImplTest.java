package kr.system.reselling.shoes.service.integration.domain;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.entity.IntegrationLine;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class IntegrationDomainServiceImplTest {

    private static final Instant OBSERVED_AT = Instant.parse("2026-08-24T02:59:30Z");
    private static final Instant CREATED_AT = Instant.parse("2026-08-24T03:00:00Z");
    private static final Instant VALID_UNTIL = Instant.parse("2026-08-24T03:05:00Z");

    private final IntegrationDomainService service =
            new IntegrationDomainServiceImpl(Clock.fixed(CREATED_AT, ZoneOffset.UTC));

    @Test
    void createsEmptyIntegrationWithoutSourceLines() {
        final Integration integration = integration(List.of());

        service.createIntegration(integration);

        assertThat(integration.getId()).isNotNull();
        assertThat(integration.getStatus()).isEqualTo(IntegrationStatus.PENDING);
        assertThat(integration.getCreatedAt()).isEqualTo(CREATED_AT);
        assertThat(integration.getLines()).isEmpty();
    }

    @Test
    void acceptsSellingOnlyPrice() {
        final Integration integration = integration(
                List.of(line(variant(), "100", null)), TradeType.SELLING);

        service.createIntegration(integration);

        assertThat(integration.getLines()).singleElement().satisfies(result -> {
            assertThat(result.getMaxSellingPrice().getAmount()).isEqualByComparingTo("100");
            assertThat(result.getMinBuyingPrice()).isNull();
        });
    }

    @Test
    void acceptsBuyingOnlyPrice() {
        final Integration integration = integration(
                List.of(line(variant(), null, "80")), TradeType.BUYING);

        service.createIntegration(integration);

        assertThat(integration.getLines()).singleElement().satisfies(result -> {
            assertThat(result.getMaxSellingPrice()).isNull();
            assertThat(result.getMinBuyingPrice().getAmount()).isEqualByComparingTo("80");
        });
    }

    @Test
    void aggregatesDuplicateLinesToBestPriceForEachTradeType() {
        final ArticleVariant variant = variant();
        final Integration integration = integration(List.of(
                line(variant, null, "80"),
                line(variant, null, "90"),
                line(variant, null, "70")), TradeType.BUYING);

        service.createIntegration(integration);

        assertThat(integration.getLines()).singleElement().satisfies(result -> {
            assertThat(result.getArticleVariant()).isEqualTo(variant);
            assertThat(result.getMaxSellingPrice()).isNull();
            assertThat(result.getMinBuyingPrice().getAmount()).isEqualByComparingTo("70");
            assertThat(result.getId()).isNotNull();
        });

        final Integration selling = integration(List.of(
                line(variant, "100", null),
                line(variant, "130", null),
                line(variant, "110", null)), TradeType.SELLING);
        service.createIntegration(selling);
        assertThat(selling.getLines()).singleElement().satisfies(result -> {
            assertThat(result.getArticleVariant()).isEqualTo(variant);
            assertThat(result.getMaxSellingPrice().getAmount()).isEqualByComparingTo("130");
            assertThat(result.getMinBuyingPrice()).isNull();
            assertThat(result.getId()).isNotNull();
        });
    }

    private static Integration integration(final List<IntegrationLine> lines) {
        return integration(lines, TradeType.BUYING);
    }

    private static Integration integration(
            final List<IntegrationLine> lines,
            final TradeType tradeType) {
        return Integration.builder()
                .marketId(new ProductMarketId("KREAM", "P-1"))
                .trackingId(new TrackingId(UUID.randomUUID()))
                .observationId(new ObservationId(UUID.randomUUID()))
                .tradeType(tradeType)
                .validUntil(VALID_UNTIL)
                .observedAt(OBSERVED_AT)
                .lines(lines)
                .build();
    }

    private static IntegrationLine line(
            final ArticleVariant variant,
            final String sellingPrice,
            final String buyingPrice) {
        return IntegrationLine.builder()
                .articleVariant(variant)
                .maxSellingPrice(money(sellingPrice))
                .minBuyingPrice(money(buyingPrice))
                .build();
    }

    private static Money money(final String amount) {
        return amount == null ? null : new Money(new BigDecimal(amount));
    }

    private static ArticleVariant variant() {
        return new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());
    }
}
