package kr.system.reselling.shoes.service.member.domain.entity;

import kr.system.reselling.shoes.domain.valueobject.MemberRole;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.service.member.domain.exception.MemberDomainException;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberTest {

    @Test
    void rejectsNotificationSubscriptionWhenStateIsAlreadyRequested() {
        final NotificationSettings original =
                new NotificationSettings(
                        Map.of(NotificationChannel.EMAIL, false),
                        List.of(),
                        null, null,
                        false,
                        NotificationSettings.DEFAULT_MINIMUM_PROFIT);
        final Member member = member(original);
        final NotificationSettings replacement =
                new NotificationSettings(
                        Map.of(NotificationChannel.EMAIL, false),
                        List.of(),
                        null, null,
                        false,
                        NotificationSettings.DEFAULT_MINIMUM_PROFIT);

        assertThatThrownBy(() -> member.updateNotificationSubscription(
                NotificationChannel.EMAIL,
                false,
                replacement))
                .isInstanceOf(MemberDomainException.class)
                .hasMessageContaining("channel=EMAIL enabled=false");

        assertThat(member.getNotificationSettings())
                .isSameAs(original);
    }

    @Test
    void appliesPrebuiltNotificationSettingsAfterSubscriptionStateChange() {
        final NotificationSettings original =
                new NotificationSettings(
                        Map.of(NotificationChannel.EMAIL, false),
                        List.of(),
                        null, null,
                        false,
                        NotificationSettings.DEFAULT_MINIMUM_PROFIT);
        final Member member = member(original);
        final NotificationSettings replacement =
                new NotificationSettings(
                        Map.of(NotificationChannel.EMAIL, true),
                        List.of(),
                        null, null,
                        false,
                        NotificationSettings.DEFAULT_MINIMUM_PROFIT);

        member.updateNotificationSubscription(
                NotificationChannel.EMAIL,
                true,
                replacement);

        assertThat(member.getNotificationSettings())
                .isSameAs(replacement);
        assertThat(member.isSubscribedTo(
                NotificationChannel.EMAIL))
                .isTrue();
        assertThat(original.isSubscribed(
                NotificationChannel.EMAIL))
                .isFalse();
    }

    private static Member member(
            final NotificationSettings notificationSettings) {

        return Member.builder()
                .email("member@example.com")
                .role(MemberRole.USER)
                .notificationSettings(notificationSettings)
                .build();
    }
}
