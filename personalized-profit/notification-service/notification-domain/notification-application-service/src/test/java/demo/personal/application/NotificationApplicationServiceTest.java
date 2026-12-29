package demo.personal.application;

import demo.personal.application.ports.input.NotificationHandler.CalculationResponse;
import demo.personal.application.ports.output.DeliveryOutbox;
import demo.personal.application.ports.output.MemberRepository;
import demo.personal.application.ports.output.NotificationRepository;
import demo.personal.application.ports.output.QuoteRequestOutbox;
import demo.personal.domain.Member;
import demo.personal.domain.Notification;
import demo.personal.domain.NotificationDecision;
import demo.personal.domain.NotificationDomainException;
import demo.personal.domain.NotificationDomainService;
import demo.personal.domain.NotificationEvaluatedEvent;
import demo.personal.domain.Quote;
import demo.personal.domain.QuoteRequest.Key;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificationApplicationServiceTest {
    private final MemberRepository members = mock(MemberRepository.class);
    private final NotificationRepository results = mock(NotificationRepository.class);
    private final QuoteRequestOutbox requests = mock(QuoteRequestOutbox.class);
    private final DeliveryOutbox deliveries = mock(DeliveryOutbox.class);
    private final NotificationApplicationService notifications = new NotificationApplicationService(members,
            new NotificationDomainService(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)), results, requests, deliveries);
    private final Key key = new Key("기회", "A");
    private final Quote.Calculated quote = new Quote.Calculated(key, 95, 55);

    @Test
    void rejectsReplayForAnotherMemberWithoutChangingTheOriginalDelivery() {
        assertThrows(NotificationDomainException.class, () ->
                notifications.evaluate(new CalculationResponse(new Key("기회", "B"), quote)));
        assertThrows(NotificationDomainException.class, () ->
                notifications.evaluate(new CalculationResponse(new Key("다른 기회", "A"), quote)));
        verifyNoInteractions(results, members, requests, deliveries);
    }

    @Test
    void savesAnEligibleEvaluationWithTheOriginalDeliveryKey() {
        when(members.findForPendingQuote(key)).thenReturn(Optional.of(new Member("A", true, 0, 55, true)));
        var result = notifications.evaluate(new CalculationResponse(key, quote)).orElseThrow();
        assertEquals(new Notification(quote, 55, NotificationDecision.ELIGIBLE), result);
        verify(results).save(new NotificationEvaluatedEvent(result, Instant.EPOCH));
        verify(deliveries).enqueue(key);
        verify(requests).complete(key);
    }

    @Test
    void separatesCalculationFailureFromOrdinaryThresholdMiss() {
        when(members.findForPendingQuote(any())).thenReturn(Optional.of(new Member("A", true, 0, 60, true)));
        var other = new Key("다음", "A");
        var rejected = new Quote.Rejected(other, "할인액 오류");
        var failure = notifications.evaluate(new CalculationResponse(other, rejected)).orElseThrow();
        var missed = notifications.evaluate(new CalculationResponse(key, quote)).orElseThrow();
        assertEquals(NotificationDecision.QUOTE_REJECTED, failure.decision());
        assertEquals(NotificationDecision.BELOW_MINIMUM, missed.decision());
        assertEquals(60, missed.minimumProfitWon());
        verify(results).save(new NotificationEvaluatedEvent(failure, Instant.EPOCH));
        verify(results).save(new NotificationEvaluatedEvent(missed, Instant.EPOCH));
        verify(requests).complete(other);
        verify(requests).complete(key);
        verifyNoInteractions(deliveries);
    }

    @Test
    void failedQuoteCannotBeReplacedByALaterSuccessForTheSameRequest() {
        var rejected = new Quote.Rejected(key, "계산 실패");
        var original = new Notification(rejected, 10, NotificationDecision.QUOTE_REJECTED);
        when(results.find(key)).thenReturn(Optional.of(original));
        assertThrows(NotificationDomainException.class, () -> notifications.evaluate(new CalculationResponse(key, quote)));
        assertEquals(original, notifications.evaluate(new CalculationResponse(key, rejected)).orElseThrow());
        verify(results, never()).save(any());
        verifyNoInteractions(members, deliveries, requests);
    }
}
