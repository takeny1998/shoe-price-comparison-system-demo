package demo.shoes.opportunity.domain;

import demo.shoes.opportunity.domain.MarketQuote.Price;
import demo.shoes.opportunity.domain.MarketQuote.Scope;
import demo.shoes.opportunity.domain.MarketQuote.Side;
import demo.shoes.opportunity.domain.MarketQuote.Slot;
import org.junit.jupiter.api.Test;
import java.time.Instant;
import java.util.Currency;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpportunitySnapshotTest {
    @Test
    void twoBuyingMarketsDoNotCreateAProfitCandidate() {
        var scope = new Scope("ITEM-1", "270");
        var validUntil = Instant.parse("2026-02-01T00:00:00Z");
        var krw = Currency.getInstance("KRW");
        var buyingOne = new Price(new Slot(scope, "MARKET_A", Side.BUY),
                129000, krw, "OBS-A", validUntil);
        var buyingTwo = new Price(new Slot(scope, "MARKET_C", Side.BUY),
                135000, krw, "OBS-C", validUntil);
        var decision = new OpportunitySnapshot(List.of(buyingOne, buyingTwo)).evaluate();
        assertEquals(OpportunitySnapshot.Status.MISSING_MARKET_SIDE, decision.status());
        assertTrue(decision.candidate().isEmpty());
    }
}
