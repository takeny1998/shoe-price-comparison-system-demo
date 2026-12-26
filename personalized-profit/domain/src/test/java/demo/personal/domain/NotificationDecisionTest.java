package demo.personal.domain;

import static demo.personal.domain.NotificationDecision.*;
import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class NotificationDecisionTest {
    private final QuoteRequest.Key key = new QuoteRequest.Key("기회", "A");
    private final Quote quote = new Quote.Calculated(key, 95, 55);

    @Test
    void evaluatesCurrentSubscriptionAndThresholdWithoutRepricing() {
        assertEquals(UNSUBSCRIBED, evaluate(quote, new Member("A", false, 0, 0, true)));
        assertEquals(BELOW_MINIMUM, evaluate(quote, new Member("A", true, 10, 56, true)));
        assertEquals(ELIGIBLE, evaluate(quote, new Member("A", true, 0, 55, true)));
        assertEquals(NO_DESTINATION, evaluate(quote, new Member("A", true, 0, 55, false)));
    }

    @Test
    void separatesRejectedQuoteAndNonPositiveProfit() {
        var member = new Member("A", true, 0, 0, true);
        assertEquals(QUOTE_REJECTED, evaluate(new Quote.Rejected(key, "가격 오류"), member));
        assertEquals(NO_PROFIT, evaluate(new Quote.Calculated(key, 100, 0), member));
        assertThrows(IllegalArgumentException.class, () -> evaluate(quote, new Member("B", true, 0, 0, true)));
    }
}
