package demo.common.domain.valueobject;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MoneyTest {
    @Test
    void roundsBeforeSubtractingAndExcludesZero() {
        var cost = new Money(new BigDecimal("100.005"));
        assertEquals(new BigDecimal("100.01"), cost.amount());
        assertFalse(new Money(new BigDecimal("100.014")).subtract(cost).isPositive());
        assertEquals(new BigDecimal("0.01"), new Money(new BigDecimal("100.02")).subtract(cost).amount());
    }
}
