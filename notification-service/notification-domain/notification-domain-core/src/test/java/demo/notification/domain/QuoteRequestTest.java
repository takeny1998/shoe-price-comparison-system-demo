package demo.notification.domain;

import static org.junit.jupiter.api.Assertions.*;

import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.valueobject.Quote;
import demo.notification.domain.valueobject.Quote.Calculated;

import org.junit.jupiter.api.Test;

class QuoteRequestTest {
    @Test
    void appliesDiscountToPurchaseOnly() {
        Opportunity input =
                Opportunity.builder().id("기회").buyingWon(100_003).sellingWon(150_001).build();
        Calculated result =
                assertInstanceOf(
                        Quote.Calculated.class,
                        QuoteRequest.builder()
                                .opportunity(input)
                                .memberId("A")
                                .discountWon(5_001)
                                .build()
                                .calculate());
        assertEquals(95_002, result.netCostWon());
        assertEquals(54_999, result.profitWon());
        assertEquals(49_998, input.spreadWon());
    }

    @Test
    void distinguishesFullDiscountFromInvalidBenefit() {
        Opportunity input = Opportunity.builder().id("기회").buyingWon(100).sellingWon(90).build();
        assertEquals(
                Quote.Calculated.builder()
                        .key(new QuoteRequest.Key("기회", "A"))
                        .netCostWon(0)
                        .profitWon(90)
                        .build(),
                QuoteRequest.builder()
                        .opportunity(input)
                        .memberId("A")
                        .discountWon(100)
                        .build()
                        .calculate());
        assertInstanceOf(
                Quote.Rejected.class,
                QuoteRequest.builder()
                        .opportunity(input)
                        .memberId("A")
                        .discountWon(101)
                        .build()
                        .calculate());
        assertInstanceOf(
                Quote.Rejected.class,
                QuoteRequest.builder()
                        .opportunity(input)
                        .memberId("A")
                        .discountWon(-1)
                        .build()
                        .calculate());
    }
}
