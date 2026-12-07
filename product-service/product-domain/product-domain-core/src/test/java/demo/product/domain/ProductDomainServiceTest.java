package demo.product.domain;

import demo.product.domain.exception.ProductDomainException;
import java.util.Optional;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.product.domain.event.ProfitCalculationEvent;
import java.util.List;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.domain.ProductDomainService.IncomingIntegration;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import demo.product.domain.event.IntegrationFailedEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ProductDomainServiceTest {
    private static final Instant TIME = Instant.parse("2026-12-05T01:00:00Z");
    private static final ProductMarketId MARKET = new ProductMarketId("BUY-A", "001");
    private static final Money PRICE = new Money(new BigDecimal("10000"));
    private final ProductDomainServiceImpl domain = new ProductDomainServiceImpl(Clock.fixed(TIME, ZoneOffset.UTC));

    @Test
    void rejectsAnOlderObservationWithoutChangingTheCurrentReference() {
        final Product product = product();
        final Observation current = domain.acceptCollection(product, observationFor(product, TIME), Optional.empty()).observation();
        assertThrows(ProductDomainException.class, () -> domain.acceptCollection(
                product, observationFor(product, TIME.minusSeconds(1)), Optional.of(current)));
        assertEquals(Optional.of(current.id()), product.currentObservationId());
    }

    @Test
    void interpretationChangesRevisionWithoutChangingTheFactAndApprovalReportsBothMismatches() {
        final Product product = product();
        final Observation observation = domain.acceptCollection(product, observationFor(product, TIME), Optional.empty()).observation();
        final CatalogEntryId catalogEntry = new CatalogEntryId(UUID.randomUUID());

        assertTrue(observation.updateCatalogEntry(catalogEntry));
        assertFalse(observation.updateCatalogEntry(catalogEntry));
        assertEquals(1, observation.revision());
        assertEquals(PRICE, observation.observedPrice());
        assertEquals(TIME, observation.observedAt());

        final IntegrationId integrationId = new IntegrationId(UUID.randomUUID());
        final IncomingIntegration correct = new IncomingIntegration(integrationId, observation.id(), 1);
        final IncomingIntegration wrongRevision = new IncomingIntegration(integrationId, observation.id(), 0);
        assertEquals(IntegrationApprovalStatus.APPROVED, domain.acceptIntegration(product, observation, correct).approval().status());
        assertEquals(1, domain.acceptIntegration(product, observation, wrongRevision).failureMessages().size());

        domain.acceptCollection(product, observationFor(product, TIME.plusSeconds(10)), Optional.of(observation));
        assertEquals(1, domain.acceptIntegration(product, observation, correct).failureMessages().size());
        final IntegrationFailedEvent rejected = assertInstanceOf(IntegrationFailedEvent.class,
                domain.acceptIntegration(product, observation, wrongRevision));
        assertEquals(2, rejected.failureMessages().size());
    }

    @Test
    void approvalChecksTheObservationActuallyPassedToTheDomain() {
        final Product product = product();
        final Observation previous = domain.acceptCollection(product, observationFor(product, TIME), Optional.empty()).observation();
        final Observation current = domain.acceptCollection(
                product, observationFor(product, TIME.plusSeconds(10)), Optional.of(previous)).observation();
        final IncomingIntegration request = new IncomingIntegration(new IntegrationId(UUID.randomUUID()),
                current.id(), previous.revision());

        assertEquals(IntegrationApprovalStatus.FAILED, domain.acceptIntegration(product, previous, request).approval().status());
        assertFalse(domain.acceptIntegration(product, previous, request).failureMessages().isEmpty());
    }

    @Test
    void rejectsAnObservationBelongingToAnotherProduct() {
        final Product owner = product();
        final Product other = product();
        assertThrows(ProductDomainException.class,
                () -> domain.acceptCollection(owner, observationFor(other, TIME), Optional.empty()));
        assertTrue(owner.currentObservationId().isEmpty());
    }

    private Product product() {
        final Product product = Product.builder().market(MARKET).tradeType(TradeType.BUYING)
                .currentObservationId(Optional.empty()).build();
        product.initialize();
        return product;
    }

    private Observation observationFor(final Product product, final Instant observedAt) {
        return Observation.builder().id(new ObservationId(UUID.randomUUID())).productId(product.productId())
                .observedPrice(PRICE).observedAt(observedAt).validUntil(TIME.plusSeconds(100))
                .catalogEntryId(Optional.empty()).build();
    }

    @Test
    void computesTheThreeSyntheticDiscountsInProduct() {
        assertEquals(PRICE, domain.calculateBuyingPrice(PRICE, MembershipGrade.LEVEL_0));
        assertEquals(new Money(new BigDecimal("8000")), domain.calculateBuyingPrice(PRICE, MembershipGrade.LEVEL_1));
        assertEquals(new Money(new BigDecimal("5000")), domain.calculateBuyingPrice(PRICE, MembershipGrade.LEVEL_2));
    }

    @Test
    void returnsAFailureForEitherMissingQuoteBasisAndCalculatesWhenBothArePresent() {
        final Optional<Money> observed = Optional.of(PRICE);
        final Optional<Money> missing = Optional.empty();
        for (final ProfitCalculationEvent event : List.of(
                domain.calculateProfit(missing, observed, MembershipGrade.LEVEL_0),
                domain.calculateProfit(observed, missing, MembershipGrade.LEVEL_0),
                domain.calculateProfit(missing, missing, MembershipGrade.LEVEL_0))) {
            assertEquals(ProfitCalculationStatus.FAILED, event.status());
            assertEquals(Optional.empty(), event.profit());
            assertEquals(List.of("견적 근거가 되는 관측을 찾을 수 없습니다."), event.failureMessages());
        }

        final ProfitCalculationEvent calculated = domain.calculateProfit(
                observed, Optional.of(new Money(new BigDecimal("15000"))), MembershipGrade.LEVEL_1);
        assertEquals(ProfitCalculationStatus.COMPLETED, calculated.status());
        assertEquals(Optional.of(new Money(new BigDecimal("7000"))), calculated.profit());
    }
}
