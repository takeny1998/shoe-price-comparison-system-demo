package demo.catalog.domain;

import demo.catalog.domain.exception.CatalogEntryDomainException;
import java.util.Optional;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.valueobject.BindingText;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class CatalogRegistrationTest {
    @Test
    void keepsTheOriginalBindingOnRegistrationAndRejectsConflictingOwners() {
        final CatalogDomainServiceImpl domain = new CatalogDomainServiceImpl(Clock.systemUTC());
        final BindingText key = new BindingText("BUY-A:001");
        final CatalogBinding.Draft binding = new CatalogBinding.Draft(key);
        final demo.catalog.domain.event.CatalogEntryRegisteredEvent registered = domain.registerEntry(Optional.empty(), new CatalogEntry.Draft(List.of(binding, binding)));
        final CatalogEntry first = registered.entry();
        final CatalogEntry second = domain.registerEntry(Optional.empty(),
                new CatalogEntry.Draft(List.of(new CatalogBinding.Draft(new BindingText("SELL-B:001"))))).entry();
        final CatalogEntry target = CatalogEntry.registrationTarget(List.of(first)).orElseThrow();
        assertTrue(domain.registerEntry(Optional.of(target), new CatalogEntry.Draft(List.of(binding))).added().isEmpty());
        assertEquals(List.of(registered.added().getFirst().id()), target.bindings().stream().map(item -> item.id()).toList());
        assertThrows(CatalogEntryDomainException.class, () -> CatalogEntry.registrationTarget(List.of(first, second)));
    }
}
