package kr.system.reselling.shoes.service.opportunity.domain;

import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Opportunity;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Profit;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.ContributionLine;
import kr.system.reselling.shoes.service.opportunity.domain.valueobject.OpportunityId;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class OpportunityDomainServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-08-20T01:00:00Z");
    private static final ProductMarketId SELLING_MARKET = new ProductMarketId("KREAM", "SELL-1");
    private static final ProductMarketId BUYING_MARKET = new ProductMarketId("POIZON", "BUY-1");

    private final OpportunityDomainService service = new OpportunityDomainServiceImpl();

    @Test
    void appliesContributionChangesToEachAffectedVariantWithoutCreatingProfits() {
        final ArticleVariant variantA = variant();
        final ArticleVariant variantB = variant();
        final Opportunity buyingA = opportunity(BUYING_MARKET, variantA, null, "5000.00");
        final Opportunity sellingA = opportunity(SELLING_MARKET, variantA, "6000.00", null);
        final Opportunity buyingB = opportunity(BUYING_MARKET, variantB, null, "9000.00");
        final Opportunity sellingB = opportunity(SELLING_MARKET, variantB, "10000.00", null);
        final List<Opportunity> opportunities = new ArrayList<>(List.of(buyingA, sellingA, buyingB, sellingB));
        final ObservationId observationId = observationId();
        final Contribution contribution = Contribution.builder()
                .integrationId(new IntegrationId(UUID.randomUUID()))
                .observationId(observationId)
                .marketId(SELLING_MARKET)
                .authorityAt(NOW)
                .integratedAt(NOW.plusSeconds(1))
                .validUntil(NOW.plusSeconds(300))
                .lines(List.of(
                        line(variantA, "6500.00"),
                        line(variantB, "12000.00")))
                .build();
        contribution.initialize(NOW);

        service.applyContribution(contribution, opportunities, NOW.plusSeconds(2));

        assertThat(contribution.getProfits()).isEmpty();
        assertThat(opportunities).filteredOn(opportunity -> opportunity.getArticleVariant().equals(variantA))
                .filteredOn(opportunity -> SELLING_MARKET.equals(opportunity.getMarketId()))
                .singleElement().satisfies(opportunity -> assertThat(opportunity.getMaxSellingPrice())
                        .isEqualTo(money("6500.00")));
        assertThat(opportunities).filteredOn(opportunity -> opportunity.getArticleVariant().equals(variantB))
                .filteredOn(opportunity -> SELLING_MARKET.equals(opportunity.getMarketId()))
                .singleElement().satisfies(opportunity -> assertThat(opportunity.getMaxSellingPrice())
                        .isEqualTo(money("12000.00")));
    }

    @Test
    void calculatesCurrentProfitsForRequestedVariantsAcrossAllEffectiveMarkets() {
        final ArticleVariant requestedOne = variant();
        final ArticleVariant requestedTwo = variant();
        final ArticleVariant unrequested = variant();
        final ProductMarketId secondSeller = new ProductMarketId("KREAM", "SELL-2");
        final List<Opportunity> opportunities = List.of(
                opportunity(BUYING_MARKET, requestedOne, null, "100000.00"),
                opportunity(SELLING_MARKET, requestedOne, "300000.00", null),
                opportunity(secondSeller, requestedOne, "260000.00", null),
                opportunity(BUYING_MARKET, requestedTwo, null, "250000.00"),
                opportunity(SELLING_MARKET, requestedTwo, "300000.00", null),
                opportunity(BUYING_MARKET, unrequested, null, "100000.00"),
                opportunity(SELLING_MARKET, unrequested, "500000.00", null));

        final List<Profit> profits = service.releaseProfits(releasingContribution(),
                List.of(requestedOne, requestedTwo, requestedOne), opportunities, NOW).getProfits();

        assertThat(profits).hasSize(3);
        assertThat(profits).filteredOn(profit -> profit.getArticleVariant().equals(requestedOne))
                .extracting(Profit::getAmount)
                .containsExactly(money("200000.00"), money("160000.00"));
        assertThat(profits).filteredOn(profit -> profit.getArticleVariant().equals(requestedTwo))
                .singleElement().satisfies(profit -> assertThat(profit.getAmount())
                        .isEqualTo(money("50000.00")));
        assertThat(profits).noneMatch(profit -> profit.getArticleVariant().equals(unrequested));
        assertThat(profits).allSatisfy(profit -> {
            assertThat(profit.getSellingObservationId()).isNotNull();
            assertThat(profit.getBuyingObservationId()).isNotNull();
            assertThat(profit.getCreatedAt()).isEqualTo(NOW);
        });
    }

    @Test
    void excludesExpiredInactiveMissingAndNonPositiveMarketPairs() {
        final ArticleVariant variant = variant();
        final Opportunity validBuy = opportunity(BUYING_MARKET, variant, null, "100000.00");
        final Opportunity expiredSell = opportunity(SELLING_MARKET, variant, "300000.00", null);
        expiredSell.deactivate(observationId(), NOW, NOW, NOW, NOW.minusSeconds(1));
        final Opportunity inactiveBuy = opportunity(
                new ProductMarketId("POIZON", "INACTIVE"), variant, null, "50000.00");
        inactiveBuy.deactivate(observationId(), NOW, NOW, NOW, NOW.minusSeconds(1));
        final Opportunity equalSell = opportunity(
                new ProductMarketId("KREAM", "EQUAL"), variant, "100000.00", null);
        final Opportunity lowerSell = opportunity(
                new ProductMarketId("KREAM", "LOWER"), variant, "90000.00", null);
        final Opportunity expiredBuy = Opportunity.builder()
                .id(new OpportunityId(UUID.randomUUID()))
                .marketId(new ProductMarketId("POIZON", "EXPIRED"))
                .articleVariant(variant)
                .observationId(observationId())
                .minBuyingPrice(money("1.00"))
                .authorityAt(NOW.minusSeconds(60))
                .integratedAt(NOW.minusSeconds(30))
                .validUntil(NOW)
                .build();
        final ArticleVariant oneSidedVariant = variant();
        final Opportunity oneSidedBuy = opportunity(BUYING_MARKET, oneSidedVariant, null, "100.00");

        final List<Profit> profits = service.releaseProfits(releasingContribution(), List.of(variant),
                List.of(validBuy, expiredSell, inactiveBuy, equalSell, lowerSell, expiredBuy,
                        oneSidedBuy), NOW).getProfits();

        assertThat(profits).isEmpty();
    }

    @Test
    void createsCurrentProfitEvenWhenPriceAndObservationMatchHistoricalCalculation() {
        final ArticleVariant variant = variant();
        final Opportunity buying = opportunity(BUYING_MARKET, variant, null, "100000.00");
        final Opportunity selling = opportunity(SELLING_MARKET, variant, "300000.00", null);

        final List<Profit> profits = service.releaseProfits(releasingContribution(),
                List.of(variant), List.of(buying, selling), NOW).getProfits();

        assertThat(profits).hasSize(1);
        assertThat(profits.getFirst().getAmount()).isEqualTo(money("200000.00"));
    }

    @Test
    void retainsLastPositiveEvaluationForSameMarketPairInFirstEncounterOrder() {
        final ArticleVariant variant = variant();
        final Opportunity buying = opportunity(BUYING_MARKET, variant, null, "100000.00");
        final Opportunity first = opportunity(SELLING_MARKET, variant, "300000.00", null);
        final Opportunity secondMarket = opportunity(new ProductMarketId("KREAM", "SELL-2"),
                variant, "250000.00", null);
        final Opportunity last = opportunity(SELLING_MARKET, variant, "260000.00", null);
        final Opportunity nonPositive = opportunity(SELLING_MARKET, variant, "90000.00", null);
        final Contribution contribution = releasingContribution();
        final List<Profit> profits = service.releaseProfits(contribution, List.of(variant),
                List.of(buying, first, secondMarket, last, nonPositive), NOW).getProfits();
        assertThat(profits).extracting(Profit::getAmount)
                .containsExactly(money("160000.00"), money("150000.00"));
        assertThat(profits.getFirst().getSellingObservationId()).isEqualTo(last.getObservationId());
        assertThat(contribution.getReleasedAt()).isEqualTo(NOW);
    }

    private static Contribution releasingContribution() {
        final Contribution contribution = Contribution.builder()
                .integrationId(new IntegrationId(UUID.randomUUID()))
                .observationId(observationId()).marketId(SELLING_MARKET)
                .authorityAt(NOW).integratedAt(NOW).validUntil(NOW.plusSeconds(300))
                .build();
        contribution.initialize(NOW);
        contribution.updateStatus(kr.system.reselling.shoes.domain.valueobject.ContributionStatus.COMPLETED);
        return contribution;
    }

    private static Opportunity opportunity(final ProductMarketId marketId,
                                          final ArticleVariant variant,
                                          final String selling,
                                          final String buying) {
        return Opportunity.builder()
                .id(new OpportunityId(UUID.randomUUID()))
                .marketId(marketId)
                .articleVariant(variant)
                .observationId(observationId())
                .maxSellingPrice(money(selling))
                .minBuyingPrice(money(buying))
                .authorityAt(NOW.minusSeconds(60))
                .integratedAt(NOW.minusSeconds(30))
                .validUntil(NOW.plusSeconds(300))
                .build();
    }

    private static ContributionLine line(final ArticleVariant variant, final String selling) {
        return ContributionLine.builder()
                .articleVariant(variant)
                .sellingPrice(money(selling))
                .authorityAt(NOW)
                .validUntil(NOW.plusSeconds(300))
                .build();
    }

    private static ArticleVariant variant() {
        return new ArticleVariant(UUID.randomUUID(), UUID.randomUUID());
    }

    private static ObservationId observationId() {
        return new ObservationId(UUID.randomUUID());
    }

    private static Money money(final String value) {
        return value == null ? null : new Money(new BigDecimal(value));
    }
}
