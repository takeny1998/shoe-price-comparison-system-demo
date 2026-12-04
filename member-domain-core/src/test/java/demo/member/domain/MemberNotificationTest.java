package demo.member.domain;

import demo.member.domain.MemberNotification.Decision;
import demo.member.domain.MemberNotification.Delivery;
import demo.member.domain.MemberNotification.Rule;
import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.*;

class MemberNotificationTest {
    @Test
    void distinguishesMissingQuoteThresholdAndConsent() {
        var subscribed = MemberNotification.begin(new Rule("A", true, 4000, "가상 견적"));
        assertEquals(Decision.CALCULATION_FAILED, subscribed.decide(OptionalInt.empty()).decision());
        assertEquals(Decision.BELOW_THRESHOLD, subscribed.decide(OptionalInt.of(3999)).decision());
        assertEquals(Decision.ELIGIBLE, subscribed.decide(OptionalInt.of(4000)).decision());

        var unsubscribed = MemberNotification.begin(new Rule("B", false, 4000, "가상 견적"));
        assertEquals(Decision.NOT_SUBSCRIBED, unsubscribed.decision());
        assertSame(unsubscribed, unsubscribed.decide(OptionalInt.of(5000)));
    }

    @Test
    void ignoresLateFailureAfterRetryBeginsAndNeverRetriesSuccess() {
        var pending = MemberNotification.begin(new Rule("A", true, 4000, "가상 견적"))
                .decide(OptionalInt.of(4000));
        var failed = pending.finish(1, false);
        assertEquals(Delivery.FAILED, failed.delivery());
        var retry = failed.retry();
        assertEquals(2, retry.attempt());
        assertSame(retry, retry.finish(1, false));
        var sent = retry.finish(2, true);
        assertEquals(Delivery.SENT, sent.delivery());
        assertSame(sent, sent.retry());
    }
}
