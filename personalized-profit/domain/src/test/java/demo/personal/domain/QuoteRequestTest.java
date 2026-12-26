package demo.personal.domain;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class QuoteRequestTest {
    @Test
    void appliesDiscountToPurchaseOnly() {
        var input = new Opportunity("기회", 100_000, 150_000);
        var result = assertInstanceOf(Quote.Calculated.class, new QuoteRequest(input, "A", 5_000).calculate());
        assertEquals(95_000, result.netCostWon());
        assertEquals(55_000, result.profitWon());
        assertEquals(50_000, input.spreadWon());
    }

    @Test
    void distinguishesFullDiscountFromInvalidBenefit() {
        var input = new Opportunity("기회", 100, 90);
        assertEquals(new Quote.Calculated(new QuoteRequest.Key("기회", "A"), 0, 90),
                new QuoteRequest(input, "A", 100).calculate());
        assertInstanceOf(Quote.Rejected.class, new QuoteRequest(input, "A", 101).calculate());
    }
}
