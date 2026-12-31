package demo.common.domain.valueobject;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

class MoneyTest {
    @Test
    void roundsBeforeSubtractingAndExcludesZero() {
        Money cost = new Money(new BigDecimal("100.005"));
        assertEquals(new BigDecimal("100.01"), cost.amount());
        assertFalse(new Money(new BigDecimal("100.014")).subtract(cost).isPositive());
        assertEquals(new BigDecimal("0.01"), new Money(new BigDecimal("100.02")).subtract(cost).amount());
    }
}
