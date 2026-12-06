package demo.catalog.dataaccess;

import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.application.ports.input.CatalogApplicationService;
import demo.catalog.application.ports.input.CatalogApplicationService.CatalogEntryResult;
import demo.catalog.application.ports.input.CatalogApplicationService.RegisterCommand;
import demo.catalog.application.ports.input.CatalogApplicationService.RegisterResult;
import demo.catalog.application.ports.input.CatalogApplicationService.TransferCommand;
import demo.catalog.application.ports.input.CatalogApplicationService.TransferResult;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.common.domain.BindingText;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import java.time.Clock;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;
import org.junit.jupiter.api.AfterAll;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class CatalogOwnershipTest {
    private static final ValidatorFactory VALIDATION = Validation.byDefaultProvider().configure()
            .messageInterpolator(new ParameterMessageInterpolator()).buildValidatorFactory();

    @AfterAll
    static void closeValidator() {
        VALIDATION.close();
    }
    private final MemoryCatalogEntryRepository store = new MemoryCatalogEntryRepository();
    private final CatalogApplicationService catalog = new CatalogApplicationServiceImpl(
            store, store, new CatalogDomainServiceImpl(Clock.systemUTC()),
            new CatalogEntryDataMapper(), VALIDATION.getValidator());

    @Test
    void rejectsInvalidRegistrationAndTransferBeforeStoringChanges() {
        final BindingText binding = new BindingText("BUY-A:001");
        assertThrows(ConstraintViolationException.class,
                () -> catalog.registerEntry(new RegisterCommand(List.of(binding, binding))));
        assertTrue(catalog.findBindingOwner(binding).isEmpty());

        final CatalogEntryResult registered = catalog.registerEntry(new RegisterCommand(List.of(binding))).entry();
        assertThrows(ConstraintViolationException.class,
                () -> catalog.transferBindings(new TransferCommand(registered.id(), registered.id())));
        assertEquals(registered, catalog.findEntry(registered.id()).orElseThrow());
    }

    @Test
    void keepsBindingIdentityAndTransfersOnlyWhenExplicitlyRequested() {
        final BindingText buy = new BindingText("BUY-A:001");
        final BindingText buyAlias = new BindingText("BUY-A:ALIAS");
        final BindingText sell = new BindingText("SELL-B:001");
        final RegisterResult first = catalog.registerEntry(new RegisterCommand(List.of(buy, buyAlias)));
        final RegisterResult second = catalog.registerEntry(new RegisterCommand(List.of(sell)));
        final TransferResult moved = catalog.transferBindings(new TransferCommand(first.entry().id(), second.entry().id()));
        assertEquals(first.added(), moved.moved());
        assertTrue(catalog.findEntry(first.entry().id()).orElseThrow().bindings().isEmpty());
        final CatalogEntryResult target = catalog.findEntry(second.entry().id()).orElseThrow();
        assertEquals(3, target.bindings().size());
        assertEquals(first.entry().bindings(), target.bindings().subList(1, 3));
        assertEquals(target, catalog.registerEntry(new RegisterCommand(List.of(buy))).entry());
    }
}
