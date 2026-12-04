package demo.shoes.catalog.domain;

import demo.shoes.catalog.domain.ListingBinding.Key;
import demo.shoes.catalog.domain.ListingBinding.Target;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ListingBindingTest {
    @Test
    void rejectsSecondTargetForTheSameListing() {
        var target = new Target("ITEM-1", "270");
        var binding = ListingBinding.register(new Key("MARKET_A", "A-1001", "270"), target);

        assertThrows(IllegalStateException.class, () -> binding.linkTo(new Target("ITEM-2", "270")));
        assertEquals(target, binding.target());
        assertSame(binding, binding.linkTo(target));
    }
}
