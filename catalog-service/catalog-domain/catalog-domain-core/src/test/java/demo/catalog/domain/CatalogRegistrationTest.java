package demo.catalog.domain;

import demo.catalog.domain.exception.CatalogEntryDomainException;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import demo.common.domain.valueobject.BindingText;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class CatalogRegistrationTest {
    @Test
    void keepsTheOriginalBindingOnRegistrationAndRejectsConflictingOwners() {
        final CatalogDomainServiceImpl domain = new CatalogDomainServiceImpl(Clock.systemUTC());
        final BindingText key = new BindingText("BUY-A:001");
        final CatalogBinding binding = CatalogBinding.builder().text(key).build();
        final CatalogBinding duplicate = CatalogBinding.builder().text(key).build();
        final CatalogEntry first = CatalogEntry.builder().bindings(List.of()).build();
        assertNull(first.id());
        final CatalogEntryRegisteredEvent registered = domain.registerEntry(first, List.of(binding, duplicate));
        assertSame(first, registered.entry());
        assertSame(binding, registered.added().getFirst());
        assertNotNull(binding.id());
        assertNull(duplicate.id());
        final CatalogEntry second = domain.registerEntry(CatalogEntry.builder().bindings(List.of()).build(),
                List.of(CatalogBinding.builder().text(new BindingText("SELL-B:001")).build())).entry();
        final CatalogEntry target = CatalogEntry.registrationTarget(List.of(first)).orElseThrow();
        assertTrue(domain.registerEntry(target, List.of(binding)).added().isEmpty());
        assertEquals(List.of(registered.added().getFirst().id()), target.bindings().stream().map(item -> item.id()).toList());
        assertThrows(CatalogEntryDomainException.class, () -> CatalogEntry.registrationTarget(List.of(first, second)));
    }
}
