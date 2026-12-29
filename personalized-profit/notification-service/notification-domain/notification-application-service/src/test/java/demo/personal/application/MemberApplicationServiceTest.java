package demo.personal.application;

import demo.personal.application.ports.output.MemberRepository;
import demo.personal.application.ports.output.OpportunityRepository;
import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.application.ports.output.MemberRepository.Subscriber;
import demo.personal.application.ports.input.QuoteRequestHandler.MarketPrices;
import demo.personal.domain.NotificationDomainException;
import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MemberApplicationServiceTest {
    private final MemberRepository members = mock(MemberRepository.class);
    private final OpportunityRepository opportunities = mock(OpportunityRepository.class);
    private final QuoteRequestOutbox outbox = mock(QuoteRequestOutbox.class);
    private final MemberApplicationService service = new MemberApplicationService(members, opportunities, outbox);
    private final Opportunity input = new Opportunity("기회", 100, 150);
    private final MarketPrices prices = new MarketPrices("기회", 100, 150);
    private final Subscriber a = new Subscriber("A", 5);

    @Test
    void submitsOnlySubscribedMembersOncePerOpportunity() {
        when(opportunities.find("기회")).thenReturn(Optional.of(input));
        when(members.findUnrequestedSubscribers("기회")).thenReturn(List.of(new Subscriber("C", 0)));
        var next = new QuoteRequest(input, "C", 0);
        assertEquals(List.of(next), service.request(prices).orElseThrow().requests());
        verify(outbox).enqueue(next);
        verify(outbox, never()).enqueue(new QuoteRequest(input, "A", 5));
    }

    @Test
    void refusesChangedPricesBeforeReadingAnyNewSubscribers() {
        when(opportunities.find("기회")).thenReturn(Optional.of(input));
        assertThrows(NotificationDomainException.class, () -> service.request(new MarketPrices("기회", 90, 150)));
        assertThrows(NotificationDomainException.class, () -> service.request(new MarketPrices("기회", 100, 180)));
        verifyNoInteractions(members, outbox);
    }

    @Test
    void skipsNonProfitablePricesBeforeReadingMembers() {
        service.request(new MarketPrices("동일", 100, 100));
        service.request(new MarketPrices("하락", 100, 99));
        verifyNoInteractions(members, outbox);
    }

    @Test
    void retriesAnInterruptedSubmissionWithoutRepeatingAcceptedQuotes() {
        var b = new Subscriber("B", 10);
        var c = new Subscriber("C", 15);
        when(members.findUnrequestedSubscribers("기회")).thenReturn(List.of(a, b, c)).thenReturn(List.of(b, c));
        var first = new QuoteRequest(input, "A", 5);
        var interrupted = new QuoteRequest(input, "B", 10);
        var last = new QuoteRequest(input, "C", 15);
        var failure = new IllegalStateException("접수 중단");
        doThrow(failure).doNothing().when(outbox).enqueue(interrupted);
        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.request(prices)));
        verify(outbox, never()).enqueue(last);
        assertEquals(List.of(interrupted, last), service.request(prices).orElseThrow().requests());
        verify(outbox).enqueue(first);
        verify(outbox, times(2)).enqueue(interrupted);
        verify(outbox).enqueue(last);
    }

    @Test
    void submitsAnotherOpportunityForTheSameMemberEvenAtTheSamePrices() {
        when(members.findUnrequestedSubscribers(anyString())).thenReturn(List.of(a));
        var next = new Opportunity("다음", 100, 150);
        service.request(prices);
        service.request(new MarketPrices("다음", 100, 150));
        verify(outbox).enqueue(new QuoteRequest(input, "A", 5));
        verify(outbox).enqueue(new QuoteRequest(next, "A", 5));
    }
}
