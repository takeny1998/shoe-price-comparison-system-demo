package kr.system.reselling.shoes.service.member.domain.entity;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.domain.valueobject.MemberRole;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.service.member.domain.exception.MemberDomainException;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import kr.system.reselling.shoes.service.member.domain.valueobject.PasswordCredential;
import kr.system.reselling.shoes.service.member.domain.valueobject.ProviderAccount;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Getter
@SuperBuilder
public class Member extends AggregateRoot<MemberId> {

    private @NonNull String email;

    private @NonNull MemberRole role;

    private @Nullable PasswordCredential passwordCredential;

    @Builder.Default
    private @NonNull List<ProviderAccount> providerAccounts = List.of();

    private @NonNull NotificationSettings notificationSettings;

    public void validate() {
        getProviderAccounts().forEach(ProviderAccount::validate);
    }

    public void initialize() {
        setId(new MemberId(UUID.randomUUID()));
    }

    public void addPasswordCredential(final @NonNull PasswordCredential credential) {
        validate();
        credential.validate();
        if (passwordCredential != null) {
            throw new MemberDomainException("Member에는 PasswordCredential을 하나만 등록할 수 있습니다.");
        }
        passwordCredential = credential;
    }

    public void addProviderAccount(final @NonNull ProviderAccount providerAccount) {
        providerAccount.validate();
        if (providerAccounts.contains(providerAccount)) {
            throw new MemberDomainException("이미 동일한 ProviderAccount가 연결되어 있습니다.");
        }
        providerAccounts = new ArrayList<>(providerAccounts);
        providerAccounts.add(providerAccount);
    }

    public void enableDiscordNotification(final @NonNull ProviderAccount discordProviderAccount,
            final @NonNull NotificationSettings notificationSettings) {
        if (isSubscribedTo(NotificationChannel.DISCORD)) {
            throw new MemberDomainException("이미 요청한 notification channel 상태입니다. channel=%s enabled=true"
                    .formatted(NotificationChannel.DISCORD));
        }
        if (!"https://discord.com".equals(discordProviderAccount.getIssuer())) {
            throw new MemberDomainException("Discord 알림에는 Discord ProviderAccount가 필요합니다.");
        }
        if (!providerAccounts.contains(discordProviderAccount)) {
            throw new MemberDomainException("Member에 연결되지 않은 Discord ProviderAccount입니다.");
        }
        replaceNotificationSettings(notificationSettings);
    }

    public void replaceNotificationSettings(
            final @NonNull NotificationSettings notificationSettings) {

        this.notificationSettings =
                notificationSettings;
    }

    public void updateNotificationSubscription(
            final @NonNull NotificationChannel channel,
            final boolean subscribed,
            final @NonNull NotificationSettings notificationSettings) {

        if (isSubscribedTo(channel)
                == subscribed) {

            throw new MemberDomainException(
                    "이미 요청한 notification channel 상태입니다. channel=%s enabled=%s"
                            .formatted(
                                    channel,
                                    subscribed));
        }

        this.notificationSettings =
                notificationSettings;
    }

    public boolean isSubscribedTo(
            final @NonNull NotificationChannel channel) {

        return notificationSettings
                .isSubscribed(channel);
    }

    public @NonNull List<ProviderAccount> getProviderAccounts() {
        return Collections.unmodifiableList(providerAccounts);
    }
}
