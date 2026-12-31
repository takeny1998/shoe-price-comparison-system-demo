package demo.collection.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.collection.application.mapper.CollectionDataMapper;
import demo.collection.application.outbox.model.replacement.ProductReplacementEventPayload;
import demo.collection.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.UpdateItemCommand;
import demo.collection.application.ports.output.repository.CollectionRepository;
import demo.collection.application.ports.output.repository.ProductRepository;
import demo.collection.application.ports.output.repository.ReplacementOutboxRepository;
import demo.collection.domain.CollectionDomainServiceImpl;
import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.exception.CollectionNotFoundException;
import demo.common.domain.exception.InvalidPricePeriodException;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.outbox.OutboxJson;
import demo.outbox.OutboxStatus;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;

import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.validation.beanvalidation.MethodValidationInterceptor;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;

class CollectionApplicationServiceImplTest {
    private final Instant now = Instant.parse("2026-12-05T00:01:00Z");
    private final Clock clock = Clock.fixed(now, ZoneOffset.UTC);
    private final Product product = Product.builder().id(new ProductId(UUID.randomUUID()))
            .marketId(new ProductMarketId("구매", "상품")).tradeType(TradeType.BUYING).build();
    private final Collection collection = Collection.builder().id(new CollectionId(UUID.randomUUID()))
            .productId(product.productId()).price(new Money(BigDecimal.TEN))
            .period(new PriceValidityPeriod(now.minusSeconds(30), now.plusSeconds(60))).build();

    @Test
    void rejectsBadInputBeforeStorageAndDoesNotRepublishUnchangedItem() {
        ProductRepository products = mock(ProductRepository.class);
        CollectionRepository collections = mock(CollectionRepository.class);
        ReplacementOutboxRepository outbox = mock(ReplacementOutboxRepository.class);
        CollectionDomainServiceImpl domain = new CollectionDomainServiceImpl(clock);
        try (ValidatorFactory factory = Validation.byDefaultProvider().configure()
                .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory()) {
            CollectionApplicationServiceImpl target =
                    new CollectionApplicationServiceImpl(
                            products,
                            collections,
                            domain,
                            new CollectionDataMapper(),
                            new ReplacementOutboxHelper(outbox));
            ProxyFactory proxy = new ProxyFactory(target);
            proxy.addAdvice(new MethodValidationInterceptor(factory.getValidator()));
            CollectionApplicationService service = (CollectionApplicationService) proxy.getProxy();
            CollectionCommand bad =
                    CollectionApplicationService.CollectionCommand.builder()
                            .flowId(UUID.randomUUID())
                            .collectionId(collection.id())
                            .marketCode(product.marketId().marketCode())
                            .marketProductCode(product.marketId().marketProductCode())
                            .tradeType(product.tradeType())
                            .price(BigDecimal.ZERO)
                            .collectedAt(now)
                            .validUntil(now)
                            .build();
            ConstraintViolationException error =
                    assertThrows(ConstraintViolationException.class, () -> service.collect(bad));
            assertEquals(1, error.getConstraintViolations().size());
            assertThrows(ConstraintViolationException.class,
                    () -> service.collect(bad.toBuilder().price(new BigDecimal("0.001"))
                            .validUntil(now.plusSeconds(1)).build()));
            CollectionCommand rounded = bad.toBuilder().price(new BigDecimal("0.005"))
                    .validUntil(now.plusSeconds(1)).build();
            assertEquals(new BigDecimal("0.01"), rounded.price());
            assertTrue(factory.getValidator().validate(rounded).isEmpty());
            assertThrows(InvalidPricePeriodException.class,
                    () -> service.collect(bad.toBuilder().price(BigDecimal.ONE).build()));
            verifyNoInteractions(products, collections, outbox);
            domain.createCollection(product, collection);
            when(products.findById(product.productId())).thenReturn(Optional.of(product));
            when(collections.findById(collection.id())).thenReturn(Optional.of(collection));
            UpdateItemCommand cmd =
                    CollectionApplicationService.UpdateItemCommand.builder()
                            .flowId(UUID.randomUUID())
                            .collectionId(collection.id())
                            .itemId(new ItemId(UUID.randomUUID()))
                            .build();
            service.updateItem(cmd);
            service.updateItem(cmd);
            verify(collections).save(collection);
            verify(outbox)
                    .save(
                            argThat(
                                    message -> {
                                        ProductReplacementEventPayload payload =
                                                OutboxJson.read(
                                                        message.payload(),
                                                        ProductReplacementEventPayload.class);
                                        return message.flowId().equals(cmd.flowId())
                                                && message.createdAt().equals(now)
                                                && message.outboxStatus() == OutboxStatus.STARTED
                                                && payload.itemId().equals(cmd.itemId().value())
                                                && payload.revision() == 1
                                                && payload.collectionId()
                                                        .equals(collection.id().value())
                                                && payload.productId()
                                                        .equals(product.productId().value())
                                                && payload.marketCode()
                                                        .equals(product.marketId().marketCode())
                                                && payload.tradeType() == product.tradeType()
                                                && payload.price()
                                                        .equals(collection.price().amount())
                                                && payload.collectedAt()
                                                        .equals(collection.period().collectedAt())
                                                && payload.validUntil()
                                                        .equals(collection.period().validUntil());
                                    }));
        }
    }

    @Test
    void missingCollectionCannotStartAReplacement() {
        ProductRepository products = mock(ProductRepository.class);
        CollectionRepository collections = mock(CollectionRepository.class);
        ReplacementOutboxRepository outbox = mock(ReplacementOutboxRepository.class);
        CollectionApplicationServiceImpl service =
                new CollectionApplicationServiceImpl(
                        products,
                        collections,
                        new CollectionDomainServiceImpl(clock),
                        new CollectionDataMapper(),
                        new ReplacementOutboxHelper(outbox));
        UpdateItemCommand command =
                CollectionApplicationService.UpdateItemCommand.builder()
                        .flowId(UUID.randomUUID())
                        .collectionId(collection.id())
                        .itemId(new ItemId(UUID.randomUUID()))
                        .build();
        when(collections.findById(command.collectionId())).thenReturn(Optional.empty());

        assertThrows(CollectionNotFoundException.class, () -> service.updateItem(command));
        verify(collections, never()).save(any());
        verifyNoInteractions(products, outbox);
    }

    @Test
    void repeatedCollectionReturnsTheStoredReceiptWithoutReapplyingItsPrice() {
        ProductRepository products = mock(ProductRepository.class);
        CollectionRepository collections = mock(CollectionRepository.class);
        ReplacementOutboxRepository outbox = mock(ReplacementOutboxRepository.class);
        CollectionApplicationServiceImpl service =
                new CollectionApplicationServiceImpl(
                        products,
                        collections,
                        new CollectionDomainServiceImpl(clock),
                        new CollectionDataMapper(),
                        new ReplacementOutboxHelper(outbox));
        when(collections.findById(collection.id())).thenReturn(Optional.of(collection));
        when(products.findById(product.productId())).thenReturn(Optional.of(product));
        CollectionCommand command =
                CollectionApplicationService.CollectionCommand.builder()
                        .flowId(UUID.randomUUID())
                        .collectionId(collection.id())
                        .marketCode(product.marketId().marketCode())
                        .marketProductCode(product.marketId().marketProductCode())
                        .tradeType(product.tradeType())
                        .price(collection.price().amount())
                        .collectedAt(collection.period().collectedAt())
                        .validUntil(collection.period().validUntil())
                        .build();

        assertEquals(
                CollectionApplicationService.CollectionReceipt.builder()
                        .productId(product.productId())
                        .collectionId(collection.id())
                        .build(),
                service.collect(command));
        verify(collections).findById(collection.id());
        verifyNoMoreInteractions(collections);
        verify(products).findById(product.productId());
        verifyNoMoreInteractions(products);
        verifyNoInteractions(outbox);
    }
}
