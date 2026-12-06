package demo.catalog.domain;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.BindingText;
import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

final class CatalogRegistrationTest {
    @Test
    void keepsTheOriginalBindingOnRegistrationAndRejectsConflictingOwners() {
        final var domain = new CatalogDomainServiceImpl(Clock.systemUTC());
        final var first = new CatalogEntry(null, List.of());
        final var second = new CatalogEntry(null, List.of());
        final var key = new BindingText("BUY-A:001");
        final var binding = new CatalogBinding(null, key);
        domain.registerEntry(first, List.of(binding, new CatalogBinding(null, key)));
        domain.registerEntry(second, List.of(new CatalogBinding(null, new BindingText("SELL-B:001"))));
        final var target = CatalogEntry.registrationTarget(List.of(first)).orElseThrow();
        assertTrue(domain.registerEntry(target, List.of(new CatalogBinding(null, key))).added().isEmpty());
        assertEquals(List.of(binding.id()), target.bindings().stream().map(CatalogBinding::id).toList());
        assertThrows(IllegalStateException.class, () -> CatalogEntry.registrationTarget(List.of(first, second)));
    }
}
