package demo.personal.application;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import demo.personal.domain.Member;
import demo.personal.domain.Opportunity;
import demo.personal.domain.QuoteRequest;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class QuoteRequestsTest {
    @Test
    @SuppressWarnings("unchecked")
    void submitsOnlySubscribedMembersOncePerOpportunity() {
        Consumer<QuoteRequest> submit = mock(Consumer.class);
        var service = new QuoteRequests();
        var input = new Opportunity("기회", 100, 150);
        var off = new Member("B", false, 0, 0, true);
        service.request(input, List.of(off), submit);
        verifyNoInteractions(submit);
        var on = new Member("A", true, 5, 90, true);
        service.request(input, List.of(off, on), submit);
        service.request(input, List.of(new Member("A", true, 10, 0, true)), submit);
        verify(submit).accept(new QuoteRequest(input, "A", 5));
        assertThrows(IllegalArgumentException.class, () ->
                service.request(new Opportunity("기회", 90, 150), List.of(on), submit));
        var newcomer = new Member("C", true, 0, 0, true);
        var changed = new Opportunity("기회", 100, 180);
        assertThrows(IllegalArgumentException.class, () ->
                service.request(changed, List.of(newcomer), submit));
        assertThrows(IllegalArgumentException.class, () ->
                service.request(changed, List.of(newcomer, on), submit));
        verifyNoMoreInteractions(submit);
        service.request(input, List.of(newcomer), submit);
        verify(submit).accept(new QuoteRequest(input, "C", 0));
        verifyNoMoreInteractions(submit);
    }

    @Test
    @SuppressWarnings("unchecked")
    void retriesAnInterruptedSubmissionWithoutRepeatingAcceptedQuotes() {
        Consumer<QuoteRequest> submit = mock(Consumer.class);
        var service = new QuoteRequests();
        var input = new Opportunity("첫 기회", 100, 150);
        var a = new Member("A", true, 5, 0, true);
        var b = new Member("B", true, 10, 0, true);
        var c = new Member("C", true, 15, 0, true);
        var members = List.of(a, b, c);
        var first = new QuoteRequest(input, "A", 5);
        var interrupted = new QuoteRequest(input, "B", 10);
        var last = new QuoteRequest(input, "C", 15);
        var failure = new IllegalStateException("견적 접수 중단");
        doThrow(failure).doNothing().when(submit).accept(interrupted);

        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.request(input, members, submit)));
        verify(submit).accept(first);
        verify(submit).accept(interrupted);
        verifyNoMoreInteractions(submit);

        service.request(input, members, submit);
        service.request(input, members, submit);
        verify(submit, times(2)).accept(interrupted);
        verify(submit).accept(last);
        verifyNoMoreInteractions(submit);
    }

    @Test
    @SuppressWarnings("unchecked")
    void submitsAnotherOpportunityForTheSameMemberEvenAtTheSamePrices() {
        Consumer<QuoteRequest> submit = mock(Consumer.class);
        var service = new QuoteRequests();
        var a = new Member("A", true, 5, 0, true);
        var first = new Opportunity("첫 기회", 100, 150);
        var next = new Opportunity("다음 기회", 100, 150);
        service.request(first, List.of(a), submit);
        service.request(next, List.of(a), submit);
        verify(submit).accept(new QuoteRequest(first, "A", 5));
        verify(submit).accept(new QuoteRequest(next, "A", 5));
        verifyNoMoreInteractions(submit);
    }
}
