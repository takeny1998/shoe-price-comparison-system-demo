package kr.system.reselling.shoes.service.member.domain;

import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.entity.Notification;
import kr.system.reselling.shoes.service.member.domain.event.NotificationCalculatedEvent;
import kr.system.reselling.shoes.service.member.domain.event.NotificationEvent;
import kr.system.reselling.shoes.service.member.domain.event.NotificationFailedEvent;
import kr.system.reselling.shoes.service.member.domain.exception.NotificationDomainException;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationStatus;
import kr.system.reselling.shoes.domain.valueobject.MemberRole;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationDomainServiceImplTest {
    private static final Instant NOW = Instant.parse("2026-08-21T00:00:00Z");
    private static final MemberId MEMBER_ID = new MemberId(UUID.randomUUID());
    private static final PaymentMethod CARD = new PaymentMethod("카드", "삼성카드");

    @Test
    void satisfiesWhenProfitMeetsMinimumAndDeliveryTargetIsAvailable() {
        final Notification notification = notification(MEMBER_ID, NotificationChannel.DISCORD);

        final NotificationEvent result = create(
                notification,
                member(MEMBER_ID, NotificationChannel.DISCORD, true),
                ProfitCalculationStatus.COMPLETED,
                money("5000.00"),
                List.of(),
                true);

        assertThat(result).isInstanceOf(NotificationCalculatedEvent.class);
        final NotificationCalculatedEvent event = (NotificationCalculatedEvent) result;
        assertThat(event.getProfit().getAmount()).isEqualByComparingTo("5000.00");
        assertThat(notification.getId()).isNotNull();
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.SATISFIED);
        assertThat(notification.getMinimumProfitAtEvaluation().getAmount()).isEqualByComparingTo("5000.00");
        assertThat(notification.getFailureMessages()).isEmpty();
        assertThat(notification.getCreatedAt()).isEqualTo(NOW);
        assertThat(event.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void calculatesBelowMinimumWithoutDeliveryTargetAndPreservesEvaluationSnapshot() {
        final Notification notification = notification(MEMBER_ID, NotificationChannel.DISCORD);
        final Member member = member(MEMBER_ID, NotificationChannel.DISCORD, true);

        final NotificationEvent result = create(
                notification,
                member,
                ProfitCalculationStatus.COMPLETED,
                money("4999.00"),
                List.of(),
                false);

        assertThat(result).isInstanceOf(NotificationCalculatedEvent.class);
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.CALCULATED);
        assertThat(notification.getMinimumProfitAtEvaluation().getAmount()).isEqualByComparingTo("5000.00");

        member.replaceNotificationSettings(member.getNotificationSettings().withMinimumProfit(money("10000.00")));

        assertThat(notification.getMinimumProfitAtEvaluation().getAmount()).isEqualByComparingTo("5000.00");
    }

    @Test
    void satisfiesWhenProfitExceedsMinimum() {
        final Notification notification = notification(MEMBER_ID, NotificationChannel.DISCORD);

        create(
                notification,
                member(MEMBER_ID, NotificationChannel.DISCORD, true),
                ProfitCalculationStatus.COMPLETED,
                money("5001.00"),
                List.of(),
                true);

        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.SATISFIED);
        assertThat(notification.getMinimumProfitAtEvaluation().getAmount()).isEqualByComparingTo("5000.00");
    }

    @Test
    void satisfiesAtMinimumProfitAndCalculatesBelowIt() {
        final Member member = member(MEMBER_ID, NotificationChannel.DISCORD, true);
        member.replaceNotificationSettings(
                member.getNotificationSettings().withMinimumProfit(money("200000.00")));
        final Notification atMinimum = notification(MEMBER_ID, NotificationChannel.DISCORD);

        final NotificationEvent satisfied = create(
                atMinimum, member, ProfitCalculationStatus.COMPLETED,
                money("200000.00"), List.of(), true);

        assertThat(atMinimum.getStatus()).isEqualTo(NotificationStatus.SATISFIED);
        assertThat(((NotificationCalculatedEvent) satisfied).getProfit().getAmount())
                .isEqualByComparingTo("200000.00");

        final Notification belowMinimum = notification(MEMBER_ID, NotificationChannel.DISCORD);
        create(belowMinimum, member, ProfitCalculationStatus.COMPLETED,
                money("199999.00"), List.of(), false);

        assertThat(belowMinimum.getStatus()).isEqualTo(NotificationStatus.CALCULATED);
    }

    @Test
    void preservesProductFailureMessagesOnFailedNotification() {
        final Notification notification = notification(MEMBER_ID, NotificationChannel.DISCORD);
        final List<String> failures = List.of("buying product unavailable", "price not found");

        final NotificationEvent result = create(
                notification, null, ProfitCalculationStatus.FAILED, null, failures, false);

        assertFailed(result, notification, failures);
    }

    @Test
    void failsWhenProfitIsZeroOrNegative() {
        assertFailedCalculation(
                money("0.00"),
                "Notification 수익성 조건을 충족하지 못했습니다.");
        assertFailedCalculation(
                money("-100.00"),
                "Notification 수익성 조건을 충족하지 못했습니다.");
    }

    @Test
    void failsWhenMemberIsMissingOrNotSubscribed() {
        assertFailedCalculation(null, true, "Notification 대상 Member가 존재하지 않습니다.");
        assertFailedCalculation(
                member(MEMBER_ID, NotificationChannel.DISCORD, false), true,
                "Notification channel 구독이 비활성화되어 있습니다.");
    }

    @Test
    void failsWhenDiscordDeliveryTargetIsMissing() {
        assertFailedCalculation(
                member(MEMBER_ID, NotificationChannel.DISCORD, true), false,
                "Discord 알림 연동 대상이 존재하지 않습니다.");
    }

    @Test
    void rejectsUnsupportedChannel() {
        final Notification unsupported = notification(MEMBER_ID, NotificationChannel.EMAIL);
        assertThatThrownBy(() -> create(
                unsupported,
                member(MEMBER_ID, NotificationChannel.EMAIL, true),
                ProfitCalculationStatus.COMPLETED,
                money("500.00"), List.of(), true))
                .isInstanceOf(NotificationDomainException.class)
                .hasMessageContaining("지원하지 않는 Notification channel");
        assertThat(unsupported.getId()).isNull();

    }

    @Test
    void rejectsDuplicateInitializationAndBlankFailureReason() {
        final Notification initialized = notification(MEMBER_ID, NotificationChannel.DISCORD);
        initialized.initialize(NOW.minusSeconds(1));

        assertThatThrownBy(() -> create(
                initialized,
                member(MEMBER_ID, NotificationChannel.DISCORD, true),
                ProfitCalculationStatus.COMPLETED,
                money("500.00"), List.of(), true))
                .isInstanceOf(NotificationDomainException.class)
                .hasMessageContaining("이미 초기화된 Notification");

        final Notification missingFailureReason = notification(MEMBER_ID, NotificationChannel.DISCORD);
        assertThatThrownBy(() -> create(
                missingFailureReason, member(MEMBER_ID, NotificationChannel.DISCORD, true),
                ProfitCalculationStatus.FAILED, null, List.of(" "), true))
                .isInstanceOf(NotificationDomainException.class)
                .hasMessageContaining("실패 사유는 필수");
        assertThat(missingFailureReason.getId()).isNull();
        assertThat(missingFailureReason.getStatus()).isNull();
    }

    @Test
    void enforcesNotificationStateTransitionsAndReadRules() {
        final Notification calculated = notification(MEMBER_ID, NotificationChannel.DISCORD);
        calculated.initialize(NOW);
        assertThat(calculated.getStatus()).isEqualTo(NotificationStatus.PENDING);
        calculated.calculate();
        assertThat(calculated.getStatus()).isEqualTo(NotificationStatus.CALCULATED);
        calculated.read(NOW.plusSeconds(1));
        assertThat(calculated.getReadAt()).isEqualTo(NOW.plusSeconds(1));
        assertThatThrownBy(() -> calculated.fail(List.of("late failure")))
                .isInstanceOf(NotificationDomainException.class);

        final Notification failed = notification(MEMBER_ID, NotificationChannel.DISCORD);
        failed.initialize(NOW);
        failed.fail(List.of("failure"));
        assertThat(failed.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThatThrownBy(() -> failed.calculate()).isInstanceOf(NotificationDomainException.class);
        assertThatThrownBy(() -> failed.read(NOW.plusSeconds(1)))
                .isInstanceOf(NotificationDomainException.class)
                .hasMessageContaining("계산 완료된 Notification만");

        final Notification pending = notification(MEMBER_ID, NotificationChannel.DISCORD);
        pending.initialize(NOW);
        assertThatThrownBy(() -> pending.fail(List.of()))
                .isInstanceOf(NotificationDomainException.class)
                .hasMessageContaining("실패 사유는 필수");

        final Notification satisfied = notification(MEMBER_ID, NotificationChannel.DISCORD);
        satisfied.initialize(NOW);
        assertThatThrownBy(satisfied::satisfy)
                .isInstanceOf(NotificationDomainException.class)
                .hasMessage("CALCULATED required");
        satisfied.calculate();
        satisfied.satisfy();
        satisfied.read(NOW.plusSeconds(2));
        assertThat(satisfied.getStatus()).isEqualTo(NotificationStatus.SATISFIED);
        assertThat(satisfied.getReadAt()).isEqualTo(NOW.plusSeconds(2));
    }

    private static void assertFailedCalculation(
            final Money profit,
            final String expectedMessage) {
        assertFailedCalculation(
                member(MEMBER_ID, NotificationChannel.DISCORD, true),
                profit,
                true,
                expectedMessage);
    }

    private static void assertFailedCalculation(
            final Member member,
            final boolean deliveryTargetAvailable,
            final String expectedMessage) {
        assertFailedCalculation(
                member,
                money("5000.00"),
                deliveryTargetAvailable,
                expectedMessage);
    }

    private static void assertFailedCalculation(
            final Member member,
            final Money profit,
            final boolean deliveryTargetAvailable,
            final String expectedMessage) {
        final Notification notification = notification(MEMBER_ID, NotificationChannel.DISCORD);
        final NotificationEvent result = create(
                notification,
                member,
                ProfitCalculationStatus.COMPLETED,
                profit,
                List.of(),
                deliveryTargetAvailable);
        assertFailed(result, notification, List.of(expectedMessage));
    }

    private static void assertFailed(
            final NotificationEvent event,
            final Notification notification,
            final List<String> failureMessages) {
        assertThat(event).isInstanceOf(NotificationFailedEvent.class);
        assertThat(event.getCreatedAt()).isEqualTo(NOW);
        assertThat(notification.getId()).isNotNull();
        assertThat(notification.getStatus()).isEqualTo(NotificationStatus.FAILED);
        assertThat(notification.getFailureMessages()).containsExactlyElementsOf(failureMessages);
    }

    private static NotificationEvent create(
            final Notification notification,
            final Member member,
            final ProfitCalculationStatus status,
            final Money profit,
            final List<String> failureMessages,
            final boolean deliveryTargetAvailable) {
        return service().createNotification(
                notification, member, status, profit, failureMessages, deliveryTargetAvailable);
    }

    private static NotificationDomainService service() {
        return new NotificationDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private static Member member(
            final MemberId memberId,
            final NotificationChannel channel,
            final boolean subscribed) {
        return Member.builder()
                .email("user@example.com")
                .role(MemberRole.USER)
                .id(memberId)
                .notificationSettings(new NotificationSettings(
                        Map.of(channel, subscribed), List.of(CARD), "MUSINSA", 6, false,
                        NotificationSettings.DEFAULT_MINIMUM_PROFIT))
                .build();
    }

    private static Notification notification(
            final MemberId memberId,
            final NotificationChannel channel) {
        return Notification.builder()
                .memberId(memberId)
                .channel(channel)
                .profitId(UUID.randomUUID())
                .build();
    }

    private static Money money(final String amount) {
        return new Money(new BigDecimal(amount));
    }
}
