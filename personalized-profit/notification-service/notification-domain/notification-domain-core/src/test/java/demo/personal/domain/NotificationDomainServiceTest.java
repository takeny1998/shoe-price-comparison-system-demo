package demo.personal.domain;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class NotificationDomainServiceTest {
    private final NotificationDomainService service = new NotificationDomainService(
            Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

    @Test
    void recordsTheThresholdAtEvaluationAndKeepsTheOriginalFailure() {
        var key = new QuoteRequest.Key("기회", "A");
        var quote = new Quote.Rejected(key, "할인액 초과");
        var event = service.evaluate(quote, new Member("A", true, 0, 70, true));
        assertEquals(Instant.EPOCH, event.occurredAt());
        assertEquals(new Notification(quote, 70, NotificationDecision.QUOTE_REJECTED), event.notification());
        assertThrows(NotificationDomainException.class, () ->
                event.notification().requireSameResponse(new Quote.Calculated(key, 10, 90)));
    }
}
