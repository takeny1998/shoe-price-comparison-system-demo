package demo.member.domain;

import demo.member.domain.valueobject.NotificationStatus;

import demo.member.domain.entity.Member;
import demo.member.domain.entity.Notification;
import demo.member.domain.valueobject.NotificationSettings;

import java.util.Optional;
import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.MembershipGrade;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProfitCalculationStatus;
import demo.member.domain.exception.NotificationDomainException;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.UUID;
import demo.member.domain.event.NotificationCalculatedEvent;
import demo.member.domain.event.NotificationFailedEvent;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

final class NotificationDomainServiceTest {
    private final NotificationDomainService domain = new NotificationDomainServiceImpl(Clock.systemUTC());
    private final MemberId id = new MemberId(UUID.randomUUID());
    private final Member subscribed = new Member(id, new NotificationSettings(true, MembershipGrade.LEVEL_0, money(5000)));

    @Test
    void distinguishesCalculationFailureQualifiedAndBelowMinimum() {
        final NotificationFailedEvent failure = assertInstanceOf(NotificationFailedEvent.class,
                domain.createNotification(candidate(), Optional.of(subscribed), ProfitCalculationStatus.FAILED, Optional.empty(), List.of("계산 실패"), true));
        assertEquals(NotificationStatus.FAILED, failure.notification().status());
        assertEquals(List.of("계산 실패"), failure.notification().failures());
        final NotificationCalculatedEvent calculation = assertInstanceOf(NotificationCalculatedEvent.class,
                domain.createNotification(candidate(), Optional.of(subscribed), ProfitCalculationStatus.COMPLETED, Optional.of(money(4000)), List.of(), false));
        assertEquals(NotificationStatus.CALCULATED, calculation.notification().status());
        assertEquals(money(4000), calculation.profit());
        assertEquals(NotificationStatus.SATISFIED,
                domain.createNotification(candidate(), Optional.of(subscribed), ProfitCalculationStatus.COMPLETED, Optional.of(money(5000)), List.of(), true).notification().status());
    }

    @Test
    void requiresMemberSubscriptionAndDeliveryTarget() {
        final Member unsubscribed = new Member(id, new NotificationSettings(false, MembershipGrade.LEVEL_0, money(5000)));
        assertEquals(NotificationStatus.FAILED,
                domain.createNotification(candidate(), Optional.empty(), ProfitCalculationStatus.COMPLETED, Optional.of(money(5000)), List.of(), true).notification().status());
        assertEquals(NotificationStatus.FAILED,
                domain.createNotification(candidate(), Optional.of(unsubscribed), ProfitCalculationStatus.COMPLETED, Optional.of(money(5000)), List.of(), true).notification().status());
        assertEquals(NotificationStatus.FAILED,
                domain.createNotification(candidate(), Optional.of(subscribed), ProfitCalculationStatus.COMPLETED, Optional.of(money(5000)), List.of(), false).notification().status());
    }

    @Test
    void rejectsPendingQuoteAndInvalidFailureReasonsBeforeWritingIdentityOrState() {
        final Notification notification = candidate();
        assertThrows(NotificationDomainException.class, () -> domain.createNotification(
                notification, Optional.of(subscribed), ProfitCalculationStatus.PENDING, Optional.empty(), List.of(), false));
        assertThrows(NotificationDomainException.class, () -> domain.createNotification(
                notification, Optional.of(subscribed), ProfitCalculationStatus.FAILED, Optional.empty(), List.of(" "), false));
        assertNull(notification.id());
        assertNull(notification.status());
    }

    private Notification candidate() {
        return Notification.builder().memberId(id).profitId(UUID.randomUUID())
                .minimumAtEvaluation(Optional.empty()).profit(Optional.empty()).failures(List.of()).build();
    }

    private Money money(final int amount) { return new Money(BigDecimal.valueOf(amount)); }
}
