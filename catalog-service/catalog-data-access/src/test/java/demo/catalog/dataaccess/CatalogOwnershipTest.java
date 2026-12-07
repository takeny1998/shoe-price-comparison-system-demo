package demo.catalog.dataaccess;

import demo.transaction.memory.MemoryTransactionManager;
import demo.transaction.memory.TransactionAdvisors;
import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.application.outbox.scheduler.product.ProductOutboxHelper;
import demo.catalog.application.ports.input.service.CatalogApplicationService;
import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogBindingTransferResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogEntryResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.InterpretationCommand;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterCommand;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.TransferBindingsCommand;
import demo.catalog.dataaccess.adapter.CatalogBindingReferenceRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogEntryRepositoryImpl;
import demo.catalog.dataaccess.adapter.CatalogMemoryTransaction;
import demo.catalog.dataaccess.adapter.ProductOutboxRepositoryImpl;
import demo.catalog.dataaccess.mapper.CatalogEntryDataAccessMapper;
import demo.catalog.dataaccess.mapper.ProductOutboxDataAccessMapper;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.catalog.application.outbox.model.product.ProductOutboxMessage;
import demo.outbox.OutboxStatus;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class CatalogOwnershipTest {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }
    private final CatalogMemoryTransaction transaction = new CatalogMemoryTransaction();
    private final ProductOutboxRepositoryImpl outbox = new ProductOutboxRepositoryImpl(transaction, new ProductOutboxDataAccessMapper());
    private final MemoryTransactionManager manager = new MemoryTransactionManager(transaction);
    private final TransactionTemplate boundary = new TransactionTemplate(manager);

    private final CatalogApplicationService catalog = catalogProxy();

    private CatalogApplicationService catalogProxy() {
        final CatalogApplicationServiceImpl application = new CatalogApplicationServiceImpl(
            new CatalogEntryRepositoryImpl(transaction, new CatalogEntryDataAccessMapper()), new CatalogBindingReferenceRepositoryImpl(transaction), new ProductOutboxHelper(outbox), new CatalogDomainServiceImpl(Clock.systemUTC()),
            new CatalogEntryDataMapper(), VALIDATION.getValidator());
        final ProxyFactory proxy = new ProxyFactory(application);
        proxy.setProxyTargetClass(true);
        proxy.addAdvisor(TransactionAdvisors.forTypes(manager, CatalogApplicationServiceImpl.class));
        return (CatalogApplicationService) proxy.getProxy();
    }

    @Test
    void rejectsInvalidRegistrationAndTransferBeforeStoringChanges() {
        final BindingText binding = new BindingText("BUY-A:001");
        assertThrows(ConstraintViolationException.class,
                () -> catalog.registerEntry(new RegisterCommand(List.of(binding, binding))));
        assertTrue(catalog.findBindingOwner(binding).isEmpty());

        final CatalogEntryResult registered = catalog.registerEntry(new RegisterCommand(List.of(binding))).entry();
        assertThrows(ConstraintViolationException.class,
                () -> catalog.transferBindings(new TransferBindingsCommand(registered.id(), registered.id())));
        assertEquals(registered, catalog.findEntry(registered.id()).orElseThrow());
    }

    @Test
    void restoresOwnershipAndPendingInterpretationsWhenTheTransactionFails() {
        final BindingText binding = new BindingText("BUY-A:001");
        final CatalogEntryResult source = catalog.registerEntry(new RegisterCommand(List.of(binding))).entry();
        final CatalogEntryResult target = catalog.registerEntry(new RegisterCommand(List.of(new BindingText("BUY-A:002")))).entry();
        catalog.interpretObservation(new InterpretationCommand(UUID.randomUUID(), new ProductId(UUID.randomUUID()),
                new ObservationId(UUID.randomUUID()), binding, Instant.EPOCH));
        boundary.executeWithoutResult(status -> outbox.findByTypeAndStatus(
                ProductOutboxMessage.PRODUCT_REINTEGRATION_FLOW_NAME, OutboxStatus.STARTED)
                .forEach(message -> outbox.updateInterpretationStatus(message.messageId(), OutboxStatus.COMPLETED)));

        assertThrows(IllegalStateException.class, () -> boundary.executeWithoutResult(status -> {
            catalog.transferBindings(new TransferBindingsCommand(source.id(), target.id()));
            assertEquals(1, outbox.findByTypeAndStatus(ProductOutboxMessage.PRODUCT_REINTEGRATION_FLOW_NAME, OutboxStatus.STARTED).size());
            throw new IllegalStateException("확정 전 실패");
        }));
        assertEquals(source.id(), catalog.findBindingOwner(binding).orElseThrow().id());
        assertTrue(outbox.findByTypeAndStatus(ProductOutboxMessage.PRODUCT_REINTEGRATION_FLOW_NAME, OutboxStatus.STARTED).isEmpty());
    }

    @Test
    void keepsBindingIdentityAndTransfersOnlyWhenExplicitlyRequested() {
        final BindingText buy = new BindingText("BUY-A:001");
        final BindingText buyAlias = new BindingText("BUY-A:ALIAS");
        final BindingText sell = new BindingText("SELL-B:001");
        final RegisterResult first = catalog.registerEntry(new RegisterCommand(List.of(buy, buyAlias)));
        final RegisterResult second = catalog.registerEntry(new RegisterCommand(List.of(sell)));
        final CatalogBindingTransferResult moved = catalog.transferBindings(new TransferBindingsCommand(first.entry().id(), second.entry().id()));
        assertEquals(first.added(), moved.moved());
        assertTrue(catalog.findEntry(first.entry().id()).orElseThrow().bindings().isEmpty());
        final CatalogEntryResult target = catalog.findEntry(second.entry().id()).orElseThrow();
        assertEquals(3, target.bindings().size());
        assertEquals(first.entry().bindings(), target.bindings().subList(1, 3));
        assertEquals(target, catalog.registerEntry(new RegisterCommand(List.of(buy))).entry());
    }
}
