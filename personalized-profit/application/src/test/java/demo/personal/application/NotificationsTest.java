package demo.personal.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.personal.domain.Member;
import demo.personal.domain.NotificationDecision;
import demo.personal.domain.Opportunity;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NotificationsTest {
    private final Notifications notifications = new Notifications();
    private final Notifications.Delivery channel = mock(Notifications.Delivery.class);

    @Test
    void rejectsReplayForAnotherMemberWithoutChangingTheOriginalDelivery() {
        var quote = new Quote.Calculated(new QuoteRequest.Key("가격", "A"), 95, 55);
        var a = new Member("A", true, 5, 55, true);
        var b = new Member("B", true, 0, 60, true);
        var original = notifications.evaluate(quote, a);

        assertThrows(IllegalArgumentException.class, () -> notifications.evaluate(quote, b));
        assertEquals(original, notifications.evaluate(quote, new Member("A", false, 0, 80, false)));
        when(channel.send(quote)).thenReturn(true);
        assertEquals(List.of(quote.key()), notifications.deliverPending(channel));
        assertThrows(IllegalArgumentException.class, () -> notifications.evaluate(quote, b));
        assertTrue(notifications.deliverPending(channel).isEmpty());
        verify(channel).send(quote);
    }

    @Test
    void retriesOnlyFailedDeliveryAndNeverReopensCompletedResult() {
        var first = new Quote.Calculated(new QuoteRequest.Key("가격", "A"), 95, 55);
        var second = new Quote.Calculated(new QuoteRequest.Key("가격", "B"), 100, 50);
        var a = new Member("A", true, 5, 55, true);
        var b = new Member("B", true, 0, 40, true);
        var saved = notifications.evaluate(first, a);
        notifications.evaluate(second, b);
        when(channel.send(first)).thenReturn(false, true);
        when(channel.send(second)).thenReturn(true);
        assertEquals(List.of(second.key()), notifications.deliverPending(channel));
        assertEquals(List.of(first.key()), notifications.deliverPending(channel));
        assertEquals(saved, notifications.evaluate(first, new Member("A", false, 0, 70, true)));
        assertTrue(notifications.deliverPending(channel).isEmpty());
        verify(channel, times(2)).send(first);
        verify(channel).send(second);
        assertThrows(IllegalArgumentException.class,
                () -> notifications.evaluate(new Quote.Calculated(first.key(), 80, 70), a));
    }

    @Test
    void separatesCalculationFailureFromOrdinaryThresholdMiss() {
        var input = new Opportunity("가격", 100, 150);
        var a = new Member("A", true, -1, 0, true);
        var b = new Member("B", true, 0, 60, true);
        var requests = new ArrayList<QuoteRequest>();
        new QuoteRequests().request(input, List.of(a, b), requests::add);
        assertEquals(2, requests.size());
        var rejected = notifications.evaluate(requests.getFirst().calculate(), a);
        var missed = notifications.evaluate(requests.getLast().calculate(), b);
        assertEquals(NotificationDecision.QUOTE_REJECTED, rejected.decision());
        assertEquals(NotificationDecision.BELOW_MINIMUM, missed.decision());
        assertEquals(60, missed.minimumProfitWon());
        assertTrue(notifications.deliverPending(channel).isEmpty());
        verifyNoInteractions(channel);
    }

    @Test
    void deliveryExceptionLeavesOnlyTheInterruptedMemberPending() {
        var a = new Quote.Calculated(new QuoteRequest.Key("가격", "A"), 95, 55);
        var b = new Quote.Calculated(new QuoteRequest.Key("가격", "B"), 100, 50);
        notifications.evaluate(a, new Member("A", true, 5, 55, true));
        notifications.evaluate(b, new Member("B", true, 0, 50, true));
        when(channel.send(a)).thenThrow(new IllegalStateException("전송 중단")).thenReturn(true);
        when(channel.send(b)).thenReturn(true);

        assertEquals(List.of(b.key()), notifications.deliverPending(channel));
        assertEquals(List.of(a.key()), notifications.deliverPending(channel));
        assertTrue(notifications.deliverPending(channel).isEmpty());
        verify(channel, times(2)).send(a);
        verify(channel).send(b);
    }

    @Test
    void failedQuoteCannotBeReplacedByALaterSuccessForTheSameRequest() {
        var a = new Member("A", true, 0, 10, true);
        var key = new QuoteRequest.Key("가격", "A");
        var rejected = new Quote.Rejected(key, "계산 실패");
        var original = notifications.evaluate(rejected, a);

        assertThrows(IllegalArgumentException.class,
                () -> notifications.evaluate(new Quote.Calculated(key, 100, 50), a));
        assertEquals(original, notifications.evaluate(rejected, a));
        assertTrue(notifications.deliverPending(channel).isEmpty());
        verifyNoInteractions(channel);
    }

    @Test
    void retriesOnlyTheUndeliveredOpportunityForTheSameMemberAtIdenticalPrices() {
        var member = new Member("A", true, 5, 50, true);
        var first = new Quote.Calculated(new QuoteRequest.Key("첫 기회", "A"), 95, 55);
        var next = new Quote.Calculated(new QuoteRequest.Key("다음 기회", "A"), 95, 55);
        notifications.evaluate(first, member);
        notifications.evaluate(next, member);
        when(channel.send(first)).thenReturn(false, true);
        when(channel.send(next)).thenReturn(true);

        assertEquals(List.of(next.key()), notifications.deliverPending(channel));
        notifications.evaluate(next, member);
        assertEquals(List.of(first.key()), notifications.deliverPending(channel));

        verify(channel, times(2)).send(first);
        verify(channel).send(next);
        verifyNoMoreInteractions(channel);
    }
}
