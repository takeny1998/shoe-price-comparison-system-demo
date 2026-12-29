package demo.collection.application;

import demo.collection.application.mapper.CollectionDataMapper;
import demo.collection.application.outbox.model.replacement.ProductReplacementEventPayload;
import demo.collection.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.collection.application.ports.output.repository.CollectionRepository;
import demo.collection.application.ports.output.repository.ProductRepository;
import demo.collection.application.ports.output.repository.ReplacementOutboxRepository;
import demo.collection.domain.CollectionDomainServiceImpl;
import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.exception.CollectionNotFoundException;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.validation.beanvalidation.MethodValidationInterceptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CollectionApplicationServiceImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final Product product = Product.builder().id(new ProductId(UUID.randomUUID()))
            .marketId(new ProductMarketId("구매", "상품")).tradeType(TradeType.BUYING).build();
    private final Collection collection = Collection.builder().id(new CollectionId(UUID.randomUUID()))
            .productId(product.productId()).price(new Money(BigDecimal.TEN))
            .collectedAt(now.minusSeconds(30)).validUntil(now.plusSeconds(60)).build();

    @Test
    void rejectsBadInputBeforeStorageAndDoesNotRepublishUnchangedItem() {
        var products = mock(ProductRepository.class);
        var collections = mock(CollectionRepository.class);
        var outbox = mock(ReplacementOutboxRepository.class);
        var domain = new CollectionDomainServiceImpl(clock);
        try (var factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            var target = new CollectionApplicationServiceImpl(products, collections, domain,
                    new CollectionDataMapper(), new ReplacementOutboxHelper(outbox));
            var proxy = new ProxyFactory(target);
            proxy.addAdvice(new MethodValidationInterceptor(factory.getValidator()));
            var service = (CollectionApplicationService) proxy.getProxy();
            var bad = new CollectionApplicationService.CollectionCommand(UUID.randomUUID(), collection.id(),
                    product.marketId(), product.tradeType(), new Money(BigDecimal.ZERO), now, now);
            var error = assertThrows(ConstraintViolationException.class, () -> service.collect(bad));
            assertEquals(2, error.getConstraintViolations().size());
            verifyNoInteractions(products, collections, outbox);
            domain.createCollection(product, collection);
            when(products.findById(product.productId())).thenReturn(Optional.of(product));
            when(collections.findById(collection.id())).thenReturn(Optional.of(collection));
            var cmd = new CollectionApplicationService.UpdateItemCommand(UUID.randomUUID(),
                    collection.id(), new ItemId(UUID.randomUUID()));
            service.updateItem(cmd);
            service.updateItem(cmd);
            verify(collections).save(collection);
            verify(outbox).save(argThat(message -> {
                var payload = OutboxJson.read(message.payload(), ProductReplacementEventPayload.class);
                return message.flowId().equals(cmd.flowId()) && message.createdAt().equals(now)
                        && message.outboxStatus() == OutboxStatus.STARTED && payload.itemId().equals(cmd.itemId().value())
                        && payload.revision() == 1 && payload.collectionId().equals(collection.id().value());
            }));
        }
    }

    @Test
    void missingCollectionCannotStartAReplacement() {
        var products = mock(ProductRepository.class);
        var collections = mock(CollectionRepository.class);
        var outbox = mock(ReplacementOutboxRepository.class);
        var service = new CollectionApplicationServiceImpl(products, collections, new CollectionDomainServiceImpl(clock),
                new CollectionDataMapper(), new ReplacementOutboxHelper(outbox));
        var command = new CollectionApplicationService.UpdateItemCommand(UUID.randomUUID(),
                collection.id(), new ItemId(UUID.randomUUID()));
        when(collections.findById(command.collectionId())).thenReturn(Optional.empty());

        assertThrows(CollectionNotFoundException.class, () -> service.updateItem(command));
        verify(collections, never()).save(any());
        verifyNoInteractions(products, outbox);
    }

    @Test
    void repeatedCollectionReturnsTheStoredReceiptWithoutReapplyingItsPrice() {
        var products = mock(ProductRepository.class);
        var collections = mock(CollectionRepository.class);
        var outbox = mock(ReplacementOutboxRepository.class);
        var service = new CollectionApplicationServiceImpl(products, collections,
                new CollectionDomainServiceImpl(clock), new CollectionDataMapper(), new ReplacementOutboxHelper(outbox));
        when(collections.findById(collection.id())).thenReturn(Optional.of(collection));
        when(products.findById(product.productId())).thenReturn(Optional.of(product));
        var command = new CollectionApplicationService.CollectionCommand(UUID.randomUUID(), collection.id(),
                product.marketId(), product.tradeType(), collection.price(), collection.collectedAt(), collection.validUntil());

        assertEquals(new CollectionApplicationService.CollectionReceipt(product.productId(), collection.id()),
                service.collect(command));
        verify(collections).findById(collection.id());
        verifyNoMoreInteractions(collections);
        verify(products).findById(product.productId());
        verifyNoMoreInteractions(products);
        verifyNoInteractions(outbox);
    }
}
