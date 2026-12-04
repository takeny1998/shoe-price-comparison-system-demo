package kr.system.reselling.shoes.service.member.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.event.MemberRegisteredEvent;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import kr.system.reselling.shoes.service.member.domain.valueobject.PasswordCredential;
import kr.system.reselling.shoes.service.member.domain.valueobject.ProviderAccount;

public interface MemberDomainService {

    @NonNull MemberRegisteredEvent register(@NonNull Member member);

    void addPasswordCredential(@NonNull Member member, @NonNull PasswordCredential credential);

    void addProviderAccount(@NonNull Member member, @NonNull ProviderAccount providerAccount);

    void enableDiscordNotification(
            @NonNull Member member,
            @NonNull ProviderAccount discordProviderAccount,
            @NonNull NotificationSettings notificationSettings);

}
