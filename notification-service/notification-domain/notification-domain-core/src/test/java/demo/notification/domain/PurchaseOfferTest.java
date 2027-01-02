package demo.notification.domain;

import static org.junit.jupiter.api.Assertions.*;

import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.exception.NotificationDomainException;
import demo.notification.domain.valueobject.PurchaseOffer;
import demo.notification.domain.valueobject.Quote;

import org.junit.jupiter.api.Test;

import java.util.List;

class PurchaseOfferTest {
    @Test
    void selectsOneBestBenefitAndRepricesFromBaseWithoutMutatingTheCandidate() {
        PurchaseOffer offer = new PurchaseOffer(120000, List.of(5000L, 16000L, 3000L));
        assertEquals(104000, offer.screeningPriceWon());
        Opportunity candidate = new Opportunity("기회", offer.screeningPriceWon(), 120000);
        QuoteRequest a = new QuoteRequest(candidate, "A", 6000);
        QuoteRequest b = new QuoteRequest(candidate, "B", 0);
        Quote.Calculated quote = assertInstanceOf(Quote.Calculated.class, a.pricedAt(offer).calculate());
        assertEquals(115000, quote.netCostWon());
        assertEquals(5000, quote.profitWon());
        assertEquals(0, assertInstanceOf(Quote.Calculated.class, b.pricedAt(offer).calculate()).profitWon());
        assertEquals(16000, a.opportunity().spreadWon());
        assertEquals(6000, a.discountWon());
    }

    @Test
    void emptyBenefitsUseBaseAndInvalidOffersCannotEnterComparison() {
        assertEquals(100, new PurchaseOffer(100, List.of()).screeningPriceWon());
        for (long invalid : List.of(-1L, 0L, 100L, 101L)) {
            assertThrows(NotificationDomainException.class, () -> new PurchaseOffer(100, List.of(invalid)));
        }
    }
}
