package demo.product.dataaccess;

import demo.transaction.memory.MemoryTransactionManager;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.outbox.OutboxStatus;
import demo.product.application.ProductApplicationServiceImpl;
import demo.product.application.ResolutionMessageListenerImpl;
import demo.product.application.mapper.ProductDataMapper;
import demo.product.application.outbox.scheduler.integration.IntegrationOutboxHelper;
import demo.product.application.ports.input.message.listener.ProductMessageListener.ReintegrationRequest;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionCommand;
import demo.product.application.ports.input.service.ProductApplicationService.CollectionReceipt;
import demo.product.dataaccess.adapter.IntegrationOutboxRepositoryImpl;
import demo.product.dataaccess.adapter.ObservationRepositoryImpl;
import demo.product.dataaccess.adapter.ProductMemoryTransaction;
import demo.product.application.outbox.model.integration.IntegrationOutboxMessage.Type;
import demo.product.dataaccess.adapter.ProductRepositoryImpl;
import demo.product.dataaccess.mapper.IntegrationOutboxDataAccessMapper;
import demo.product.dataaccess.mapper.ObservationDataAccessMapper;
import demo.product.dataaccess.mapper.ProductDataAccessMapper;
import demo.product.domain.ProductDomainServiceImpl;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        final ProductMemoryTransaction transaction = new ProductMemoryTransaction();
        final TransactionTemplate boundary = new TransactionTemplate(new MemoryTransactionManager(transaction));
        final ProductRepositoryImpl products = new ProductRepositoryImpl(transaction, new ProductDataAccessMapper());
        final ObservationRepositoryImpl observations = new ObservationRepositoryImpl(transaction, new ObservationDataAccessMapper());
        final ProductApplicationServiceImpl application = new ProductApplicationServiceImpl(
                products, observations, domain, new ProductDataMapper(), VALIDATION.getValidator());
        final CollectionCommand first = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()), MARKET,
                TradeType.BUYING, PRICE, TIME, TIME.plusSeconds(100));
        final CollectionCommand next = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()), MARKET,
                TradeType.BUYING, PRICE, TIME.plusSeconds(10), TIME.plusSeconds(100));
        final CollectionReceipt firstReceipt = boundary.execute(status -> application.collect(first));
        boundary.executeWithoutResult(status -> application.collect(next));
        assertEquals(Optional.of(next.observationId()), products.findById(firstReceipt.productId()).orElseThrow().currentObservationId());
        assertEquals(PRICE, application.findObservation(first.observationId()).orElseThrow().price());
    }

    @Test
    void restoresObservationRevisionAndIntegrationOutboxTogetherOnFailure() {
        final ProductMemoryTransaction transaction = new ProductMemoryTransaction();
        final TransactionTemplate boundary = new TransactionTemplate(new MemoryTransactionManager(transaction));
        final ProductRepositoryImpl products = new ProductRepositoryImpl(transaction, new ProductDataAccessMapper());
        final ObservationRepositoryImpl observations = new ObservationRepositoryImpl(transaction, new ObservationDataAccessMapper());
        final IntegrationOutboxRepositoryImpl productIntegrationOutbox = new IntegrationOutboxRepositoryImpl(transaction, new IntegrationOutboxDataAccessMapper());
        final ProductApplicationServiceImpl application = new ProductApplicationServiceImpl(
                products, observations, domain, new ProductDataMapper(), VALIDATION.getValidator());
        final CollectionCommand command = new CollectionCommand(UUID.randomUUID(), new ObservationId(UUID.randomUUID()),
                MARKET, TradeType.BUYING, PRICE, TIME, TIME.plusSeconds(100));
        final CollectionReceipt receipt = boundary.execute(status -> application.collect(command));
        final ReintegrationRequest request = new ReintegrationRequest(UUID.randomUUID(), UUID.randomUUID(),
                receipt.productId(), receipt.observationId(), new CatalogEntryId(UUID.randomUUID()), TIME);
        final ResolutionMessageListenerImpl resolution = new ResolutionMessageListenerImpl(
                observations, products, new ProductDataMapper(), new IntegrationOutboxHelper(productIntegrationOutbox));

        assertThrows(IllegalStateException.class, () -> boundary.executeWithoutResult(status -> {
            resolution.onReintegrationRequest(request);
            assertEquals(1, productIntegrationOutbox.findByTypeAndStatus(Type.OBSERVATION_FLOW_NAME, OutboxStatus.STARTED).size());
            throw new IllegalStateException("확정 전 실패");
        }));
        assertEquals(0, application.findObservation(receipt.observationId()).orElseThrow().revision());
        assertTrue(productIntegrationOutbox.findByTypeAndStatus(Type.OBSERVATION_FLOW_NAME, OutboxStatus.STARTED).isEmpty());

        boundary.executeWithoutResult(status -> resolution.onReintegrationRequest(request));
        assertEquals(1, application.findObservation(receipt.observationId()).orElseThrow().revision());
        assertEquals(1, productIntegrationOutbox.findByTypeAndStatus(Type.OBSERVATION_FLOW_NAME, OutboxStatus.STARTED).size());
    }

}
