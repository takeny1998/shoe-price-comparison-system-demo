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
}
