package demo.catalog.dataaccess;

import demo.catalog.application.CatalogApplicationServiceImpl;
import demo.catalog.application.mapper.CatalogEntryDataMapper;
import demo.catalog.application.ports.input.CatalogApplicationService;
import demo.catalog.application.ports.input.CatalogApplicationService.RegisterCommand;
import demo.catalog.application.ports.input.CatalogApplicationService.TransferCommand;
import demo.catalog.domain.CatalogDomainServiceImpl;
import demo.common.domain.BindingText;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class CatalogOwnershipTest {
    private final CatalogApplicationService catalog = new CatalogApplicationServiceImpl(
            new MemoryCatalogEntryRepository(), new CatalogDomainServiceImpl(Clock.systemUTC()),
            new CatalogEntryDataMapper());

    @Test
    void keepsBindingIdentityAndTransfersOnlyWhenExplicitlyRequested() {
        final BindingText buy = new BindingText("BUY-A:001");
        final BindingText buyAlias = new BindingText("BUY-A:ALIAS");
        final BindingText sell = new BindingText("SELL-B:001");
        final var first = catalog.registerEntry(new RegisterCommand(List.of(buy, buy, buyAlias)));
        final var second = catalog.registerEntry(new RegisterCommand(List.of(sell)));
        final var repeated = catalog.registerEntry(new RegisterCommand(List.of(buy)));
        assertEquals(first.entry(), repeated.entry());
        assertTrue(repeated.added().isEmpty());

        assertThrows(IllegalStateException.class,
                () -> catalog.registerEntry(new RegisterCommand(List.of(sell, buy))));
        assertEquals(first.entry(), catalog.findEntry(first.entry().id()).orElseThrow());
        assertEquals(second.entry(), catalog.findEntry(second.entry().id()).orElseThrow());

        final var moved = catalog.transferBindings(new TransferCommand(first.entry().id(), second.entry().id()));
        assertEquals(first.added(), moved.moved());
        assertTrue(catalog.findEntry(first.entry().id()).orElseThrow().bindings().isEmpty());
        final var target = catalog.findEntry(second.entry().id()).orElseThrow();
        assertEquals(3, target.bindings().size());
        assertEquals(first.entry().bindings(), target.bindings().subList(1, 3));
        assertEquals(target, catalog.registerEntry(new RegisterCommand(List.of(buy))).entry());
    }
}
