package demo.product.application;

import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionReceipt;
import demo.product.application.ports.output.repository.ObservationRepository;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.domain.ProductDomainService;
import demo.product.domain.entity.Observation;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

final class ProductCollectionApplicationTest {
    @Test
    void redeliveryReturnsTheStoredReceiptWithoutWritingOrReevaluating() {
        final ProductRepository products = mock(ProductRepository.class);
        final ObservationRepository observations = mock(ObservationRepository.class);
        final ProductDomainService domain = mock(ProductDomainService.class);
        final ProductApplicationServiceImpl application = new ProductApplicationServiceImpl(products, observations, domain, new ProductDataMapper(), mock(jakarta.validation.Validator.class), new DirectProductTransaction());
        final ObservationId observationId = new ObservationId(UUID.randomUUID());
        final ProductId productId = new ProductId(UUID.randomUUID());
        final ProductMarketId market = new ProductMarketId("BUY-A", "001");
        final Money price = new Money(BigDecimal.TEN);
        final Instant time = Instant.parse("2026-12-05T01:00:00Z");
        final Instant validUntil = time.plusSeconds(60);
        final CollectionCommand received = new CollectionCommand(UUID.randomUUID(), observationId, market, TradeType.BUYING,
                price, time, validUntil);
        when(observations.findById(observationId)).thenReturn(Optional.of(
                new Observation(observationId, productId, price, time, validUntil, time, 0, Optional.empty())));

        assertEquals(new CollectionReceipt(productId, observationId), application.collect(received));
        verify(observations).findById(observationId);
        verifyNoMoreInteractions(observations);
        verifyNoInteractions(products, domain);
    }
}
