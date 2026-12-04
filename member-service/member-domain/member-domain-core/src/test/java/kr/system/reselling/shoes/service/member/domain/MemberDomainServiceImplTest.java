package kr.system.reselling.shoes.service.member.domain;

import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import kr.system.reselling.shoes.service.member.domain.valueobject.PasswordCredential;
import kr.system.reselling.shoes.service.member.domain.valueobject.ProviderAccount;
import kr.system.reselling.shoes.service.member.domain.exception.MemberDomainException;
import kr.system.reselling.shoes.domain.valueobject.MemberRole;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MemberDomainServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-08-19T06:00:00Z");

    private final MemberDomainService domainService =
            new MemberDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void registersMemberWithExactlyOnePasswordCredentialValue() {
        final PasswordCredential credential = PasswordCredential.builder().passwordHash("hash").build();
        final Member member = passwordRegistrationShell("user@example.com", credential);

        domainService.register(member);

        assertThat(member.getId()).isNotNull();
        assertThat(member.getEmail()).isEqualTo("user@example.com");
        assertThat(member.getPasswordCredential()).isEqualTo(credential);
        assertThat(member.getProviderAccounts()).isEmpty();
        assertThat(member.isSubscribedTo(NotificationChannel.DISCORD)).isFalse();
    }

    @Test
    void rejectsRegistrationWithoutCredential() {
        final Member member = Member.builder()
                .notificationSettings(notificationSettings(false))
                .email("user@example.com")
                .role(MemberRole.USER)
                .build();

        assertThatThrownBy(() -> domainService.register(member))
                .isInstanceOf(MemberDomainException.class)
                .hasMessageContaining("정확히 한 개");
    }

    @Test
    void rejectsRegistrationWithMoreThanOneCredential() {
        final PasswordCredential credential = PasswordCredential.builder().passwordHash("hash-1").build();
        final ProviderAccount providerAccount = ProviderAccount.builder()
                .issuer("https://issuer.example")
                .subject("subject-1")
                .build();
        final Member member = Member.builder()
                .notificationSettings(notificationSettings(false))
                .email("user@example.com")
                .role(MemberRole.USER)
                .passwordCredential(credential)
                .providerAccounts(List.of(providerAccount))
                .build();

        assertThatThrownBy(() -> domainService.register(member))
                .isInstanceOf(MemberDomainException.class)
                .hasMessageContaining("정확히 한 개");
    }

    @Test
    void linksPreassembledProviderAccountToRegisteredMember() {
        final Member member = registeredMember("user@example.com");
        final ProviderAccount providerAccount = ProviderAccount.builder()
                .issuer("https://issuer.example")
                .subject("subject-1")
                .build();

        domainService.addProviderAccount(member, providerAccount);

        assertThat(member.getProviderAccounts()).contains(providerAccount);
    }

    @Test
    void rejectsDuplicateProviderAccountWithinMemberAggregate() {
        final Member member = registeredMember("user@example.com");
        final ProviderAccount first = ProviderAccount.builder()
                .issuer("https://issuer.example")
                .subject("subject-1")
                .build();
        domainService.addProviderAccount(member, first);
        final ProviderAccount duplicate = ProviderAccount.builder()
                .issuer("https://issuer.example")
                .subject("subject-1")
                .build();

        assertThatThrownBy(() -> domainService.addProviderAccount(member, duplicate))
                .isInstanceOf(MemberDomainException.class)
                .hasMessageContaining("ProviderAccount");
    }


    @Test
    void addsPasswordCredentialToProviderOnlyMember() {
        final ProviderAccount providerAccount = ProviderAccount.builder()
                .issuer("https://issuer.example")
                .subject("subject-1")
                .build();
        final Member member = Member.builder()
                .notificationSettings(notificationSettings(false))
                .email("oauth@example.com")
                .role(MemberRole.USER)
                .providerAccounts(List.of(providerAccount))
                .build();
        domainService.register(member);
        final PasswordCredential credential = PasswordCredential.builder().passwordHash("hash").build();

        domainService.addPasswordCredential(member, credential);

        assertThat(member.getPasswordCredential()).isEqualTo(credential);
        assertThat(member.getProviderAccounts()).containsExactly(providerAccount);
    }

    @Test
    void rejectsSecondPasswordCredentialEvenWhenHashDiffers() {
        final Member member = registeredMember("user@example.com");
        final PasswordCredential second = PasswordCredential.builder().passwordHash("another-hash").build();

        assertThatThrownBy(() -> domainService.addPasswordCredential(member, second))
                .isInstanceOf(MemberDomainException.class)
                .hasMessageContaining("PasswordCredential");
    }

    @Test
    void enablesDiscordNotificationForLinkedProviderAccount() {
        final Member member = registeredMemberWithDiscordProvider("discord-user");
        final ProviderAccount candidate = ProviderAccount.builder()
                .issuer("https://discord.com")
                .subject("discord-user")
                .build();

        final NotificationSettings replacement =
                notificationSettings(true);

        domainService.enableDiscordNotification(
                member,
                candidate,
                replacement);

        assertThat(member.getNotificationSettings())
                .isEqualTo(replacement);
        assertThat(member.isSubscribedTo(NotificationChannel.DISCORD)).isTrue();
    }

    @Test
    void rejectsDiscordNotificationWhenProviderAccountIsNotLinked() {
        final Member member = registeredMemberWithDiscordProvider("discord-user");
        final ProviderAccount candidate = ProviderAccount.builder()
                .issuer("https://discord.com")
                .subject("unlinked-user")
                .build();

        final NotificationSettings current =
                member.getNotificationSettings();

        assertThatThrownBy(() -> domainService.enableDiscordNotification(
                member,
                candidate,
                notificationSettings(true)))
                .isInstanceOf(MemberDomainException.class)
                .hasMessageContaining("연결되지 않은 Discord ProviderAccount");

        assertThat(member.getNotificationSettings())
                .isEqualTo(current);
    }

    @Test
    void rejectsDiscordNotificationWhenAlreadyEnabled() {
        final Member member = registeredMemberWithDiscordProvider(
                "discord-user",
                notificationSettings(true));
        final NotificationSettings current =
                member.getNotificationSettings();
        final ProviderAccount candidate = ProviderAccount.builder()
                .issuer("https://discord.com")
                .subject("discord-user")
                .build();

        assertThatThrownBy(() -> domainService.enableDiscordNotification(
                member,
                candidate,
                notificationSettings(false)))
                .isInstanceOf(MemberDomainException.class)
                .hasMessageContaining("channel=DISCORD enabled=true");

        assertThat(member.getNotificationSettings())
                .isEqualTo(current);
    }

    private Member registeredMember(final String email) {
        final PasswordCredential credential = PasswordCredential.builder().passwordHash("hash").build();
        final Member member = passwordRegistrationShell(email, credential);
        domainService.register(member);
        return member;
    }

    private Member registeredMemberWithDiscordProvider(
            final String discordUserId) {
        return registeredMemberWithDiscordProvider(
                discordUserId,
                notificationSettings(false));
    }

    private Member registeredMemberWithDiscordProvider(
            final String discordUserId,
            final NotificationSettings settings) {
        final PasswordCredential credential =
                PasswordCredential.builder()
                        .passwordHash("hash")
                        .build();
        final Member member = Member.builder()
                .email("discord@example.com")
                .role(MemberRole.USER)
                .passwordCredential(credential)
                .notificationSettings(settings)
                .build();
        domainService.register(member);
        domainService.addProviderAccount(member, ProviderAccount.builder()
                .issuer("https://discord.com")
                .subject(discordUserId)
                .build());
        return member;
    }

    private static NotificationSettings notificationSettings(
            final boolean discordEnabled) {
        return new NotificationSettings(
                discordEnabled
                        ? Map.of(NotificationChannel.DISCORD, true)
                        : Map.of(),
                List.of(),
                null, null,
                false,
                NotificationSettings.DEFAULT_MINIMUM_PROFIT);
    }

    private Member passwordRegistrationShell(final String email, final PasswordCredential credential) {
        return Member.builder()
                .email(email)
                .role(MemberRole.USER)
                .passwordCredential(credential)
                .notificationSettings(notificationSettings(false))
                .build();
    }
}
