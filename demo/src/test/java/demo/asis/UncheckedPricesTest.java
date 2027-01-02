package demo.asis;

import static org.junit.jupiter.api.Assertions.*;

import demo.asis.UncheckedPrices.Prices;

import org.junit.jupiter.api.Test;

class UncheckedPricesTest {
    private final UncheckedPrices prices = new UncheckedPrices();

    @Test
    void 확인하지_않으면_새_가격이_온_뒤에도_지난_가격으로_차액을_구한다() {
        prices.sell(260, 150_000);

        prices.hold(260, 100_000);
        assertEquals(new Prices(120_000L, 150_000L, 30_000L), prices.buy(260, 120_000));
        assertEquals(new Prices(100_000L, 150_000L, 50_000L), prices.resume(260));
    }

    @Test
    void 사이즈를_고쳐도_틀린_사이즈의_가격이_남는다() {
        prices.sell(260, 150_000);
        prices.buy(260, 100_000);

        assertEquals(new Prices(100_000L, 150_000L, 50_000L), prices.correct(260, 265));
        assertEquals(new Prices(100_000L, 160_000L, 60_000L), prices.sell(265, 160_000));
    }
}
