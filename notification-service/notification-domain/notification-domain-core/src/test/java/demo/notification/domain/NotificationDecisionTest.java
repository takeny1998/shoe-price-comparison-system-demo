package demo.notification.domain;

import static demo.notification.domain.valueobject.NotificationDecision.*;
import static org.junit.jupiter.api.Assertions.*;

import demo.notification.domain.entity.Member;
import demo.notification.domain.entity.Opportunity;
import demo.notification.domain.entity.QuoteRequest;
import demo.notification.domain.exception.NotificationDomainException;
import demo.notification.domain.valueobject.Quote;
import demo.notification.domain.valueobject.Quote.Rejected;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

class NotificationDecisionTest {
    private final NotificationDomainService service = new NotificationDomainServiceImpl(
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));
    private final QuoteRequest request =
            QuoteRequest.builder()
                    .opportunity(
                            Opportunity.builder().id("기회").buyingWon(100).sellingWon(150).build())
                    .memberId("A")
                    .discountWon(5)
                    .build();
    private final Quote quote = Quote.Calculated.builder().key(request.key()).netCostWon(95).profitWon(55).build();

    @Test
    void evaluatesCurrentSubscriptionAndThresholdWithoutRepricing() {
        assertEquals(
                UNSUBSCRIBED,
                service.evaluate(
                                request,
                                quote,
                                Member.builder()
                                        .id("A")
                                        .subscribed(false)
                                        .discountWon(0)
                                        .minimumProfitWon(0)
                                        .deliveryAvailable(true)
                                        .build())
                        .notification()
                        .decision());
        assertEquals(
                BELOW_MINIMUM,
                service.evaluate(
                                request,
                                quote,
                                Member.builder()
                                        .id("A")
                                        .subscribed(true)
                                        .discountWon(10)
                                        .minimumProfitWon(56)
                                        .deliveryAvailable(true)
                                        .build())
                        .notification()
                        .decision());
        assertEquals(
                ELIGIBLE,
                service.evaluate(
                                request,
                                quote,
                                Member.builder()
                                        .id("A")
                                        .subscribed(true)
                                        .discountWon(0)
                                        .minimumProfitWon(55)
                                        .deliveryAvailable(true)
                                        .build())
                        .notification()
                        .decision());
        assertEquals(
                NO_DESTINATION,
                service.evaluate(
                                request,
                                quote,
                                Member.builder()
                                        .id("A")
                                        .subscribed(true)
                                        .discountWon(0)
                                        .minimumProfitWon(55)
                                        .deliveryAvailable(false)
                                        .build())
                        .notification()
                        .decision());
    }

    @Test
    void separatesRejectedQuoteAndNonPositiveProfit() {
        Member member =
                Member.builder()
                        .id("A")
                        .subscribed(true)
                        .discountWon(0)
                        .minimumProfitWon(0)
                        .deliveryAvailable(true)
                        .build();
        Rejected rejected = Quote.Rejected.builder().key(request.key()).reason("가격 오류").build();
        QuoteRequest even =
                QuoteRequest.builder()
                        .opportunity(
                                Opportunity.builder()
                                        .id("동일가")
                                        .buyingWon(100)
                                        .sellingWon(100)
                                        .build())
                        .memberId("A")
                        .discountWon(0)
                        .build();
        assertEquals(QUOTE_REJECTED, service.evaluate(request, rejected, member).notification().decision());
        assertEquals(NO_PROFIT, service.evaluate(even, even.calculate(), member).notification().decision());
        for (Quote response : java.util.List.of(quote, rejected)) {
            assertThrows(
                    NotificationDomainException.class,
                    () ->
                            service.evaluate(
                                    request,
                                    response,
                                    Member.builder()
                                            .id("B")
                                            .subscribed(true)
                                            .discountWon(0)
                                            .minimumProfitWon(0)
                                            .deliveryAvailable(true)
                                            .build()));
        }
    }
}
