package kr.system.reselling.shoes.service.opportunity.domain.entity;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionLine;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OpportunityProjectionTest {

    private static final ProductMarketId MARKET = new ProductMarketId("KREAM", "P-1");

    @Test
    void appliesContributionLineAndDeactivatesWithoutChangingPrices() {
        final ObservationId previousObservationId = new ObservationId(UUID.randomUUID());
        final ObservationId currentObservationId = new ObservationId(UUID.randomUUID());
        final OpportunityId opportunityId = new OpportunityId(UUID.randomUUID());
        final ArticleVariant variant = new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());
        final Instant previousAuthorityAt = Instant.parse("2026-08-19T01:00:00Z");
        final Instant previousIntegratedAt = previousAuthorityAt.plusSeconds(1);
        final Instant currentAuthorityAt = Instant.parse("2026-08-19T02:00:00Z");
        final Instant currentIntegratedAt = currentAuthorityAt.plusSeconds(1);
        final Opportunity opportunity = Opportunity.builder()
                .id(opportunityId)
                .marketId(MARKET)
                .articleVariant(variant)
                .observationId(previousObservationId)
                .maxSellingPrice(money("100"))
                .minBuyingPrice(money("90"))
                .authorityAt(previousAuthorityAt)
                .integratedAt(previousIntegratedAt)
                .validUntil(previousAuthorityAt.plusSeconds(600))
                .build();
        final ContributionLine line = ContributionLine.builder()
                .articleVariant(variant)
                .sellingPrice(money("120"))
                .buyingPrice(money("80"))
                .authorityAt(currentAuthorityAt)
                .validUntil(currentAuthorityAt.plusSeconds(600))
                .build();

        opportunity.apply(currentObservationId, currentIntegratedAt, line);

        assertThat(opportunity.getObservationId()).isEqualTo(currentObservationId);
        assertThat(opportunity.getAuthorityAt()).isEqualTo(currentAuthorityAt);
        assertThat(opportunity.getIntegratedAt()).isEqualTo(currentIntegratedAt);
        assertThat(opportunity.getMaxSellingPrice()).isEqualTo(money("120"));
        assertThat(opportunity.getMinBuyingPrice()).isEqualTo(money("80"));
        assertThat(opportunity.getValidUntil()).isEqualTo(currentAuthorityAt.plusSeconds(600));
        assertThat(opportunity.isActive()).isTrue();

        final Instant invalidatedAt = currentIntegratedAt.plusSeconds(1);
        opportunity.deactivate(
                currentObservationId,
                currentAuthorityAt,
                currentIntegratedAt,
                currentAuthorityAt.plusSeconds(600),
                invalidatedAt);

        assertThat(opportunity.getMaxSellingPrice()).isEqualTo(money("120"));
        assertThat(opportunity.getMinBuyingPrice()).isEqualTo(money("80"));
        assertThat(opportunity.getInvalidatedAt()).isEqualTo(invalidatedAt);
        assertThat(opportunity.isActive()).isFalse();
    }

    private static Money money(final String value) {
        return new Money(new BigDecimal(value));
    }
}
