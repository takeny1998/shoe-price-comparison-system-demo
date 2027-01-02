package demo.personal.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.personal.application.ports.input.NotificationHandler.CalculationResponse;
import demo.personal.application.ports.output.DeliveryOutbox;
import demo.personal.application.ports.output.MemberRepository;
import demo.personal.application.ports.output.MemberRepository.PendingQuote;
import demo.personal.application.ports.output.NotificationRepository;
import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.domain.Member;
import demo.personal.domain.Notification;
import demo.personal.domain.NotificationDecision;
import demo.personal.domain.NotificationDomainException;
import demo.personal.domain.NotificationDomainServiceImpl;
import demo.personal.domain.NotificationEvaluatedEvent;
import demo.personal.domain.Opportunity;
import demo.personal.domain.PurchaseOffer;
import demo.personal.domain.Quote;
import demo.personal.domain.Quote.Rejected;
import demo.personal.domain.QuoteRequest;
import demo.personal.domain.QuoteRequest.Key;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

class NotificationApplicationServiceTest {
    private final MemberRepository members = mock(MemberRepository.class);
    private final NotificationRepository results = mock(NotificationRepository.class);
    private final QuoteRequestOutbox requests = mock(QuoteRequestOutbox.class);
    private final DeliveryOutbox deliveries = mock(DeliveryOutbox.class);
    private final NotificationApplicationService notifications =
            new NotificationApplicationService(
                    members,
                    new NotificationDomainServiceImpl(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                    results,
                    requests,
                    deliveries);
    private final Key key = new Key("기회", "A");
    private final QuoteRequest request =
            QuoteRequest.builder()
                    .opportunity(
                            Opportunity.builder().id("기회").buyingWon(100).sellingWon(150).build())
                    .memberId("A")
                    .discountWon(5)
                    .build();
    private final Quote.Calculated quote = Quote.Calculated.builder().key(key).netCostWon(95).profitWon(55).build();

    @Test
    void rejectsReplayForAnotherMemberWithoutChangingTheOriginalDelivery() {
        assertThrows(
                NotificationDomainException.class,
                () ->
                        notifications.evaluate(
                                CalculationResponse.builder()
                                        .requestKey(new Key("기회", "B"))
                                        .quote(quote)
                                        .build()));
        assertThrows(
                NotificationDomainException.class,
                () ->
                        notifications.evaluate(
                                CalculationResponse.builder()
                                        .requestKey(new Key("다른 기회", "A"))
                                        .quote(quote)
                                        .build()));
        verifyNoInteractions(results, members, requests, deliveries);
    }

    @Test
    void rejectsDifferentAmountsBeforeRecordingAnyResult() {
        when(members.findForPendingQuote(key))
                .thenReturn(
                        Optional.of(
                                PendingQuote.builder()
                                        .request(request)
                                        .current(
                                                Member.builder()
                                                        .id("A")
                                                        .subscribed(true)
                                                        .discountWon(0)
                                                        .minimumProfitWon(55)
                                                        .deliveryAvailable(true)
                                                        .build())
                                        .build()));
        assertThrows(
                NotificationDomainException.class,
                () ->
                        notifications.evaluate(
                                CalculationResponse.builder()
                                        .requestKey(key)
                                        .quote(
                                                Quote.Calculated.builder()
                                                        .key(key)
                                                        .netCostWon(95)
                                                        .profitWon(999)
                                                        .build())
                                        .build()));
        verify(results, never()).save(any());
        verifyNoInteractions(requests, deliveries);
    }

    @Test
    void savesAnEligibleEvaluationWithTheOriginalDeliveryKey() {
        when(members.findForPendingQuote(key))
                .thenReturn(
                        Optional.of(
                                PendingQuote.builder()
                                        .request(request)
                                        .current(
                                                Member.builder()
                                                        .id("A")
                                                        .subscribed(true)
                                                        .discountWon(0)
                                                        .minimumProfitWon(55)
                                                        .deliveryAvailable(true)
                                                        .build())
                                        .build()));
        Notification result =
                notifications
                        .evaluate(
                                CalculationResponse.builder().requestKey(key).quote(quote).build())
                        .orElseThrow();
        assertEquals(
                Notification.builder()
                        .quote(quote)
                        .minimumProfitWon(55)
                        .decision(NotificationDecision.ELIGIBLE)
                        .build(),
                result);
        verify(results)
                .save(
                        NotificationEvaluatedEvent.builder()
                                .notification(result)
                                .occurredAt(Instant.EPOCH)
                                .build());
        verify(deliveries).enqueue(key);
        verify(requests).complete(key);
    }

    @Test
    void separatesCalculationFailureFromOrdinaryThresholdMiss() {
        Member member =
                Member.builder()
                        .id("A")
                        .subscribed(true)
                        .discountWon(0)
                        .minimumProfitWon(60)
                        .deliveryAvailable(true)
                        .build();
        QuoteRequest invalid =
                QuoteRequest.builder()
                        .opportunity(
                                Opportunity.builder()
                                        .id("다음")
                                        .buyingWon(100)
                                        .sellingWon(150)
                                        .build())
                        .memberId("A")
                        .discountWon(101)
                        .build();
        Key other = invalid.key();
        when(members.findForPendingQuote(key))
                .thenReturn(
                        Optional.of(
                                PendingQuote.builder().request(request).current(member).build()));
        when(members.findForPendingQuote(other))
                .thenReturn(
                        Optional.of(
                                PendingQuote.builder().request(invalid).current(member).build()));
        Rejected rejected = Quote.Rejected.builder().key(other).reason("할인액 오류").build();
        Notification failure =
                notifications
                        .evaluate(
                                CalculationResponse.builder()
                                        .requestKey(other)
                                        .quote(rejected)
                                        .build())
                        .orElseThrow();
        Notification missed =
                notifications
                        .evaluate(
                                CalculationResponse.builder().requestKey(key).quote(quote).build())
                        .orElseThrow();
        assertEquals(NotificationDecision.QUOTE_REJECTED, failure.decision());
        assertEquals(NotificationDecision.BELOW_MINIMUM, missed.decision());
        assertEquals(60, missed.minimumProfitWon());
        verify(results)
                .save(
                        NotificationEvaluatedEvent.builder()
                                .notification(failure)
                                .occurredAt(Instant.EPOCH)
                                .build());
        verify(results)
                .save(
                        NotificationEvaluatedEvent.builder()
                                .notification(missed)
                                .occurredAt(Instant.EPOCH)
                                .build());
        verify(requests).complete(other);
        verify(requests).complete(key);
        verifyNoInteractions(deliveries);
    }

    @Test
    void failedQuoteCannotBeReplacedByALaterSuccessForTheSameRequest() {
        Rejected rejected = Quote.Rejected.builder().key(key).reason("계산 실패").build();
        Notification original =
                Notification.builder()
                        .quote(rejected)
                        .minimumProfitWon(10)
                        .decision(NotificationDecision.QUOTE_REJECTED)
                        .build();
        when(results.find(key)).thenReturn(Optional.of(original));
        assertThrows(
                NotificationDomainException.class,
                () -> notifications.evaluate(CalculationResponse.builder().requestKey(key).quote(quote).build()));
        assertEquals(
                original,
                notifications
                        .evaluate(
                                CalculationResponse.builder()
                                        .requestKey(key)
                                        .quote(rejected)
                                        .build())
                        .orElseThrow());
        verify(results, never()).save(any());
        verifyNoInteractions(members, deliveries, requests);
    }

    @Test
    void INV_11_대기_요청이_없으면_정상_금액도_저장하거나_전달하지_않는다() {
        when(results.find(key)).thenReturn(Optional.empty());
        when(members.findForPendingQuote(key)).thenReturn(Optional.empty());
        CalculationResponse response = CalculationResponse.builder().requestKey(key).quote(quote).build();

        assertTrue(notifications.evaluate(response).isEmpty());

        verify(results, never()).save(any());
        verifyNoInteractions(requests, deliveries);
    }

    @Test
    void repricesPendingRequestFromLatestOfferAndChecksCurrentMinimum() {
        var current = Member.builder().id("A").subscribed(true).deliveryAvailable(true)
                .discountWon(0).minimumProfitWon(46).build();
        when(members.findForPendingQuote(key)).thenReturn(Optional.of(new PendingQuote(request, current)));
        var result = notifications.evaluateCurrent(key, new PurchaseOffer(110, java.util.List.of(5L, 10L)))
                .orElseThrow();
        assertEquals(45, assertInstanceOf(Quote.Calculated.class, result.quote()).profitWon());
        assertEquals(NotificationDecision.BELOW_MINIMUM, result.decision());
        verify(results).save(any());
        verify(requests).complete(key);
        verifyNoInteractions(deliveries);
    }

    @Test
    void completedQuoteIsNotRecalculatedWhenPriceChanges() {
        when(members.findForPendingQuote(key)).thenReturn(Optional.empty());
        assertTrue(notifications.evaluateCurrent(key, new PurchaseOffer(110, java.util.List.of())).isEmpty());
        verifyNoInteractions(results, requests, deliveries);
    }
}
