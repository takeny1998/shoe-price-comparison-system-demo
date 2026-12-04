package demo.shoes.product.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ObservationInterpretationTest {
    @Test
    void incrementsOnlyWhenIntegrationIdentityReallyChanges() {
        var initial = ObservationInterpretation.initial();
        assertEquals(1L, initial.revision());
        var mapped = initial.reinterpret("CANONICAL-X");
        assertEquals(2L, mapped.revision());
        assertEquals(mapped, mapped.reinterpret("CANONICAL-X"));
        assertEquals(3L, mapped.reinterpret("CANONICAL-Y").revision());
        assertEquals(1L, initial.revision());
    }
}
