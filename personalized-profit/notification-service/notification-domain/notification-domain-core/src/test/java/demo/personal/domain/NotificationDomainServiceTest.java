package demo.personal.domain;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotificationDomainServiceTest {
    private final NotificationDomainService service = new NotificationDomainServiceImpl(
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

    @Test
    void validatesTheResponseAgainstTheOriginalRequestBeforeApplyingCurrentPreferences() {
        var request = new QuoteRequest(new Opportunity("기회", 100, 150), "A", 5);
        var current = new Member("A", true, 20, 55, true);
        var key = request.key();
        var event = service.evaluate(request, new Quote.Calculated(key, 95, 55), current);
        assertEquals(NotificationDecision.ELIGIBLE, event.notification().decision());
        assertThrows(NotificationDomainException.class,
                () -> service.evaluate(request, new Quote.Calculated(key, 80, 70), current));
        assertThrows(NotificationDomainException.class,
                () -> service.evaluate(request, new Quote.Calculated(key, 95, 56), current));
    }

    @Test
    void recordsTheThresholdAtEvaluationAndKeepsTheOriginalFailure() {
        var request = new QuoteRequest(new Opportunity("기회", 100, 150), "A", 101);
        var key = request.key();
        var quote = new Quote.Rejected(key, "할인액 초과");
        var event = service.evaluate(request, quote, new Member("A", true, 0, 70, true));
        assertEquals(Instant.EPOCH, event.occurredAt());
        assertEquals(new Notification(quote, 70, NotificationDecision.QUOTE_REJECTED), event.notification());
        assertThrows(NotificationDomainException.class, () ->
                event.notification().requireSameResponse(new Quote.Calculated(key, 10, 90)));
    }
}
