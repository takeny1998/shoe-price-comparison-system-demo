package demo.catalog.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CatalogBindingTest {
    @Test
    void rejectsConflictingRegistrationAndRequiresExplicitRebinding() {
        var binding = CatalogBinding.bind(null, "등대/270");
        assertSame(binding, CatalogBinding.bind(binding, "등대/270"));
        assertThrows(IllegalStateException.class, () -> CatalogBinding.bind(binding, "별빛/270"));
        var changed = binding.rebind("별빛/270");
        assertEquals(2, changed.generation());
        assertSame(changed, changed.rebind("별빛/270"));
        assertEquals(3, changed.rebind("등대/270").generation());
    }
}
