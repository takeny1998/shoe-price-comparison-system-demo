package demo.common.domain.valueobject;

import static org.junit.jupiter.api.Assertions.*;

import demo.common.domain.exception.InvalidPricePeriodException;

import org.junit.jupiter.api.Test;

import java.time.Instant;

class PriceValidityPeriodTest {
    private final Instant start = Instant.parse("2026-12-26T00:00:00Z");

    @Test
    void INV_1_수집과_같거나_이른_시각에_만료되는_가격은_없다() {
        assertThrows(
                InvalidPricePeriodException.class, () -> new PriceValidityPeriod(start, start));
        assertThrows(
                InvalidPricePeriodException.class,
                () -> new PriceValidityPeriod(start, start.minusNanos(1)));
    }

    @Test
    void PRE_1_지난_가격도_복원하고_종료_시각부터_비교에서_제외한다() {
        PriceValidityPeriod period = new PriceValidityPeriod(start, start.plusNanos(1));

        assertFalse(period.isExpiredAt(start));
        assertTrue(period.isExpiredAt(start.plusNanos(1)));
        assertTrue(period.isExpiredAt(start.plusSeconds(1)));
    }
}
