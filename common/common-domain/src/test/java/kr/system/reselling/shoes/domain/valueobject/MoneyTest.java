package kr.system.reselling.shoes.domain.valueobject;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MoneyTest {

    @Test
    void subtractsAmountsWithTwoDecimalScale() {
        assertThat(Money.subtract(money("100.00"), money("30.00"))).isEqualTo(money("70.00"));
    }

    @Test
    void positiveCheckDistinguishesZeroNegativeAndPositive() {
        assertThat(Money.isPositive(Money.ZERO)).isFalse();
        assertThat(Money.isPositive(money("-1.00"))).isFalse();
        assertThat(Money.isPositive(money("1.00"))).isTrue();
    }

    @Test
    void rejectsMissingAmountButPreservesAbsentMoney() {
        assertThatThrownBy(() -> new Money(null))
                .isInstanceOf(NullPointerException.class);
        assertThat(Money.isPositive(null)).isFalse();
        assertThat(Money.isLessOrEqualToZero(null)).isFalse();
        assertThat(Money.subtract(null, Money.ZERO)).isNull();
        assertThat(Money.isGreaterThan(null, Money.ZERO)).isFalse();
        assertThat(Money.min(null, Money.ZERO)).isEqualTo(Money.ZERO);
        assertThat(Money.max(null, Money.ZERO)).isEqualTo(Money.ZERO);
        assertThat(Money.getNullableAmount(null)).isNull();
    }

    @Test
    void percentFloorRoundsDownToWholeCurrencyUnits() {
        assertThat(money("100001").percentFloor(new BigDecimal("1.25")))
                .isEqualTo(money("1250.00"));
        assertThat(money("10000").percentFloor(new BigDecimal("2.5")))
                .isEqualTo(money("250.00"));
        assertThat(money("1").percentFloor(new BigDecimal("0.5")))
                .isEqualTo(money("0.00"));
        assertThat(money("10000").percentFloor(BigDecimal.ZERO))
                .isEqualTo(money("0.00"));
    }

    @Test
    void floorsToTheSpecifiedCurrencyUnit() {
        assertThat(new Money(new BigDecimal("1362.20"))
                .floor(BigDecimal.TEN).getAmount())
                .isEqualByComparingTo("1360.00");

        assertThat(new Money(new BigDecimal("1360.00"))
                .floor(BigDecimal.TEN).getAmount())
                .isEqualByComparingTo("1360.00");

        assertThat(new Money(new BigDecimal("9.99"))
                .floor(BigDecimal.TEN).getAmount())
                .isEqualByComparingTo("0.00");

        assertThat(new Money(new BigDecimal("1362.20"))
                .floor(BigDecimal.valueOf(100)).getAmount())
                .isEqualByComparingTo("1300.00");
    }

    @Test
    void nonNegativeClampsOnlyNegativeAmountsToZero() {
        assertThat(money("10").subtract(money("20")).nonNegative())
                .isEqualTo(Money.ZERO);
        assertThat(money("10").subtract(money("5")).nonNegative())
                .isEqualTo(money("5.00"));
    }

    private Money money(final String amount) {
        return new Money(new BigDecimal(amount));
    }
}
