package demo.asis;

import static org.junit.jupiter.api.Assertions.*;

import demo.asis.OverwrittenPrices.Prices;

import org.junit.jupiter.api.Test;

class OverwrittenPricesTest {
    private final OverwrittenPrices prices = new OverwrittenPrices();

    @Test
    void 늦게_끝난_지난_가격이_새_가격을_덮어쓴다() {
        prices.sell(260, 150_000);
        prices.buy(260, 120_000);

        assertEquals(new Prices(100_000L, 150_000L, 50_000L), prices.buy(260, 100_000));
    }

    @Test
    void 사이즈를_고쳐도_틀린_사이즈의_가격이_남는다() {
        prices.sell(260, 150_000);
        prices.buy(260, 100_000);

        assertEquals(new Prices(100_000L, 150_000L, 50_000L), prices.correct(260, 265));
        assertEquals(new Prices(100_000L, 160_000L, 60_000L), prices.sell(265, 160_000));
    }
}
