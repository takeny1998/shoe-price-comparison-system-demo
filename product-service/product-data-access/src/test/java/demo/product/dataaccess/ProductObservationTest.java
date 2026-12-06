package demo.product.dataaccess;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.IntegrationId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.product.application.ProductApplicationServiceImpl;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.ports.input.ProductApplicationService.CollectionCommand;
import demo.product.domain.ProductDomainService.IncomingIntegration;
import demo.product.domain.ProductDomainServiceImpl;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.valueobject.IntegrationApprovalStatus;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class ProductObservationTest {
    private static final Instant TIME = Instant.parse("2026-12-05T01:00:00Z");
    private static final ProductMarketId MARKET = new ProductMarketId("BUY-A", "001");
    private static final Money PRICE = new Money(new BigDecimal("10000"));
    private final ProductDomainServiceImpl domain = new ProductDomainServiceImpl(Clock.fixed(TIME, ZoneOffset.UTC));

    @Test
    void collectionKeepsFirstFactOnRedeliveryAndRejectsOutOfOrderFacts() {
        final var products = new MemoryProductRepository();
        final var observations = new MemoryObservationRepository();
        final var application = new ProductApplicationServiceImpl(products, observations, domain, new ProductDataMapper());
        final var first = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()), MARKET,
                TradeType.BUYING, PRICE, TIME, TIME.plusSeconds(100));
        final var next = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()), MARKET,
                TradeType.BUYING, PRICE, TIME.plusSeconds(10), TIME.plusSeconds(100));
        final var late = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()), MARKET,
                TradeType.BUYING, PRICE, TIME.plusSeconds(5), TIME.plusSeconds(100));

        final var firstReceipt = application.collect(first);
        application.collect(next);
        assertEquals(firstReceipt, application.collect(first));
        assertThrows(IllegalStateException.class, () -> application.collect(late));
        assertEquals(next.observationId(), products.findById(firstReceipt.productId()).orElseThrow().currentObservationId());
        assertEquals(PRICE, application.findObservation(first.observationId()).orElseThrow().price());
        assertTrue(application.findObservation(late.observationId()).isEmpty());
    }

    @Test
    void interpretationChangesRevisionWithoutChangingTheFactAndApprovalReportsBothMismatches() {
        final Product product = Product.initialize(MARKET, TradeType.BUYING);
        final Observation observation = domain.acceptCollection(product, null, new ObservationId(UUID.randomUUID()),
                PRICE, TIME, TIME.plusSeconds(100));
        final CatalogEntryId catalogEntry = new CatalogEntryId(UUID.randomUUID());

        assertTrue(observation.updateCatalogEntry(catalogEntry));
        assertFalse(observation.updateCatalogEntry(catalogEntry));
        assertEquals(1, observation.revision());
        assertEquals(PRICE, observation.observedPrice());
        assertEquals(TIME, observation.observedAt());

        final IntegrationId integrationId = new IntegrationId(UUID.randomUUID());
        final var correct = new IncomingIntegration(integrationId, observation.id(), 1);
        final var wrongRevision = new IncomingIntegration(integrationId, observation.id(), 0);
        assertEquals(IntegrationApprovalStatus.APPROVED, domain.acceptIntegration(product, observation, correct).approval().status());
        assertEquals(1, domain.acceptIntegration(product, observation, wrongRevision).failures().size());

        domain.acceptCollection(product, observation, new ObservationId(UUID.randomUUID()), PRICE,
                TIME.plusSeconds(10), TIME.plusSeconds(100));
        assertEquals(1, domain.acceptIntegration(product, observation, correct).failures().size());
        assertEquals(2, domain.acceptIntegration(product, observation, wrongRevision).failures().size());
    }

    @Test
    void computesTheThreeSyntheticDiscountsInProduct() {
        assertEquals(PRICE, domain.calculateBuyingPrice(PRICE, MembershipGrade.LEVEL_0));
        assertEquals(new Money(new BigDecimal("8000")), domain.calculateBuyingPrice(PRICE, MembershipGrade.LEVEL_1));
        assertEquals(new Money(new BigDecimal("5000")), domain.calculateBuyingPrice(PRICE, MembershipGrade.LEVEL_2));
    }
}
