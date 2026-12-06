package demo.member.domain;

import demo.member.domain.valueobject.NotificationStatus;

import demo.member.domain.entity.Member;
import demo.member.domain.entity.Notification;
import demo.member.domain.valueobject.NotificationSettings;

import java.util.Optional;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import demo.member.domain.event.NotificationCalculatedEvent;
import demo.member.domain.event.NotificationFailedEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

final class NotificationDomainServiceTest {
    private final NotificationDomainService domain = new NotificationDomainServiceImpl(Clock.systemUTC());
    private final MemberId id = new MemberId(UUID.randomUUID());
    private final Member subscribed = new Member(id, new NotificationSettings(true, MembershipGrade.LEVEL_0, money(5000)));

    @Test
    void distinguishesCalculationFailureQualifiedAndBelowMinimum() {
        final Notification.Draft draft = new Notification.Draft(id, UUID.randomUUID());
        final NotificationFailedEvent failure = assertInstanceOf(NotificationFailedEvent.class,
                domain.createNotification(draft, Optional.of(subscribed), Optional.empty(), List.of("계산 실패"), true));
        assertEquals(NotificationStatus.FAILED, failure.notification().status());
        final NotificationCalculatedEvent calculation = assertInstanceOf(NotificationCalculatedEvent.class,
                domain.createNotification(draft, Optional.of(subscribed), Optional.of(money(4000)), List.of(), false));
        assertEquals(NotificationStatus.CALCULATED, calculation.notification().status());
        assertEquals(money(4000), calculation.profit());
        assertEquals(NotificationStatus.SATISFIED,
                domain.createNotification(new Notification.Draft(id, UUID.randomUUID()), Optional.of(subscribed), Optional.of(money(5000)), List.of(), true).notification().status());
    }

    @Test
    void requiresMemberSubscriptionAndDeliveryTarget() {
        final Member unsubscribed = new Member(id, new NotificationSettings(false, MembershipGrade.LEVEL_0, money(5000)));
        assertEquals(NotificationStatus.FAILED,
                domain.createNotification(new Notification.Draft(id, UUID.randomUUID()), Optional.empty(), Optional.of(money(5000)), List.of(), true).notification().status());
        assertEquals(NotificationStatus.FAILED,
                domain.createNotification(new Notification.Draft(id, UUID.randomUUID()), Optional.of(unsubscribed), Optional.of(money(5000)), List.of(), true).notification().status());
        assertEquals(NotificationStatus.FAILED,
                domain.createNotification(new Notification.Draft(id, UUID.randomUUID()), Optional.of(subscribed), Optional.of(money(5000)), List.of(), false).notification().status());
    }

    private Money money(final int amount) { return new Money(BigDecimal.valueOf(amount)); }
}
