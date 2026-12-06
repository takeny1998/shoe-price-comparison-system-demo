package demo.member.domain;

import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

final class NotificationDomainServiceTest {
    private final NotificationDomainService domain = new NotificationDomainServiceImpl(Clock.systemUTC());
    private final MemberId id = new MemberId(UUID.randomUUID());
    private final Member subscribed = new Member(id, new NotificationSettings(true, MembershipGrade.LEVEL_0, money(5000)));

    @Test
    void distinguishesCalculationFailureQualifiedAndBelowMinimum() {
        assertEquals(Notification.Status.FAILED,
                domain.createNotification(notification(), subscribed, null, List.of("계산 실패"), true).status());
        assertEquals(Notification.Status.CALCULATED,
                domain.createNotification(notification(), subscribed, money(4000), List.of(), false).status());
        assertEquals(Notification.Status.SATISFIED,
                domain.createNotification(notification(), subscribed, money(5000), List.of(), true).status());
    }

    @Test
    void requiresMemberSubscriptionAndDeliveryTarget() {
        final Member unsubscribed = new Member(id, new NotificationSettings(false, MembershipGrade.LEVEL_0, money(5000)));
        assertEquals(Notification.Status.FAILED,
                domain.createNotification(notification(), null, money(5000), List.of(), true).status());
        assertEquals(Notification.Status.FAILED,
                domain.createNotification(notification(), unsubscribed, money(5000), List.of(), true).status());
        assertEquals(Notification.Status.FAILED,
                domain.createNotification(notification(), subscribed, money(5000), List.of(), false).status());
    }

    private Notification notification() {
        return new Notification(null, id, UUID.randomUUID(), null, null, null, null, List.of());
    }

    private Money money(final int amount) { return new Money(BigDecimal.valueOf(amount)); }
}
