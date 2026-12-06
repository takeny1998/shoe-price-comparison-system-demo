package demo.product.domain;

import demo.product.domain.exception.ProductDomainException;
import java.util.Optional;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.product.domain.ProductDomainService.IncomingIntegration;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.valueobject.IntegrationApprovalStatus;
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
        final Product product = Product.initialize(MARKET, TradeType.BUYING);
        final Observation current = domain.acceptCollection(product, Optional.empty(), new ObservationId(UUID.randomUUID()),
                PRICE, TIME, TIME.plusSeconds(100));
        assertThrows(ProductDomainException.class, () -> domain.acceptCollection(product, Optional.of(current),
                new ObservationId(UUID.randomUUID()), PRICE, TIME.minusSeconds(1), TIME.plusSeconds(100)));
        assertEquals(Optional.of(current.id()), product.currentObservationId());
    }

    @Test
    void interpretationChangesRevisionWithoutChangingTheFactAndApprovalReportsBothMismatches() {
        final Product product = Product.initialize(MARKET, TradeType.BUYING);
        final Observation observation = domain.acceptCollection(product, Optional.empty(), new ObservationId(UUID.randomUUID()),
                PRICE, TIME, TIME.plusSeconds(100));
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
        assertEquals(1, domain.acceptIntegration(product, observation, wrongRevision).failures().size());

        domain.acceptCollection(product, Optional.of(observation), new ObservationId(UUID.randomUUID()), PRICE,
                TIME.plusSeconds(10), TIME.plusSeconds(100));
        assertEquals(1, domain.acceptIntegration(product, observation, correct).failures().size());
        final IntegrationFailedEvent rejected = assertInstanceOf(IntegrationFailedEvent.class,
                domain.acceptIntegration(product, observation, wrongRevision));
        assertEquals(2, rejected.failures().size());
    }

    @Test
    void approvalChecksTheObservationActuallyPassedToTheDomain() {
        final Product product = Product.initialize(MARKET, TradeType.BUYING);
        final Observation previous = domain.acceptCollection(product, Optional.empty(), new ObservationId(UUID.randomUUID()),
                PRICE, TIME, TIME.plusSeconds(100));
        final Observation current = domain.acceptCollection(product, Optional.of(previous), new ObservationId(UUID.randomUUID()),
                PRICE, TIME.plusSeconds(10), TIME.plusSeconds(100));
        final IncomingIntegration request = new IncomingIntegration(new IntegrationId(UUID.randomUUID()),
                current.id(), previous.revision());

        assertEquals(IntegrationApprovalStatus.FAILED, domain.acceptIntegration(product, previous, request).approval().status());
        assertFalse(domain.acceptIntegration(product, previous, request).failures().isEmpty());
    }

    @Test
    void computesTheThreeSyntheticDiscountsInProduct() {
        assertEquals(PRICE, domain.calculateBuyingPrice(PRICE, MembershipGrade.LEVEL_0));
        assertEquals(new Money(new BigDecimal("8000")), domain.calculateBuyingPrice(PRICE, MembershipGrade.LEVEL_1));
        assertEquals(new Money(new BigDecimal("5000")), domain.calculateBuyingPrice(PRICE, MembershipGrade.LEVEL_2));
    }
}
