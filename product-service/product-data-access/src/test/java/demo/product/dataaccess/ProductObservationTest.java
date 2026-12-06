package demo.product.dataaccess;

import java.util.Optional;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.product.application.ProductApplicationServiceImpl;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.ports.input.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.ProductApplicationService.CollectionReceipt;
import demo.product.domain.ProductDomainServiceImpl;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class ProductObservationTest {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }
    private static final Instant TIME = Instant.parse("2026-12-05T01:00:00Z");
    private static final ProductMarketId MARKET = new ProductMarketId("BUY-A", "001");
    private static final Money PRICE = new Money(new BigDecimal("10000"));
    private final ProductDomainServiceImpl domain = new ProductDomainServiceImpl(Clock.fixed(TIME, ZoneOffset.UTC));

    @Test
    void snapshotKeepsTheFirstObservationWhenTheCurrentReferenceChanges() {
        final MemoryProductRepository products = new MemoryProductRepository();
        final MemoryObservationRepository observations = new MemoryObservationRepository();
        final ProductApplicationServiceImpl application = new ProductApplicationServiceImpl(products, observations, domain, new ProductDataMapper(), VALIDATION.getValidator());
        final CollectionCommand first = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()), MARKET,
                TradeType.BUYING, PRICE, TIME, TIME.plusSeconds(100));
        final CollectionCommand next = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()), MARKET,
                TradeType.BUYING, PRICE, TIME.plusSeconds(10), TIME.plusSeconds(100));
        final CollectionReceipt firstReceipt = application.collect(first);
        application.collect(next);
        assertEquals(Optional.of(next.observationId()), products.findById(firstReceipt.productId()).orElseThrow().currentObservationId());
        assertEquals(PRICE, application.findObservation(first.observationId()).orElseThrow().price());
    }

}
