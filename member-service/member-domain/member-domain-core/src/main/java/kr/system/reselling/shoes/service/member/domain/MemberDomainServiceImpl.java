package kr.system.reselling.shoes.service.member.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.event.MemberRegisteredEvent;
import kr.system.reselling.shoes.service.member.domain.exception.MemberDomainException;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import kr.system.reselling.shoes.service.member.domain.valueobject.PasswordCredential;
import kr.system.reselling.shoes.service.member.domain.valueobject.ProviderAccount;
import lombok.RequiredArgsConstructor;

import java.time.Clock;

@RequiredArgsConstructor
public class MemberDomainServiceImpl implements MemberDomainService {

    private final Clock clock;

    @Override
    public @NonNull MemberRegisteredEvent register(final @NonNull Member member) {
        if (member.getId() != null) {
            throw new MemberDomainException("이미 등록된 Member는 다시 등록할 수 없습니다.");
        }
        final int authenticationCount = (member.getPasswordCredential() == null ? 0 : 1)
                + member.getProviderAccounts().size();
        if (authenticationCount != 1) {
            throw new MemberDomainException("Member 가입 시 Authentication은 정확히 한 개여야 합니다.");
        }
        member.validate();
        member.initialize();

        return MemberRegisteredEvent.builder()
                .member(member)
                .createdAt(clock.instant())
                .build();
    }

    @Override
    public void addPasswordCredential(final @NonNull Member member, final @NonNull PasswordCredential credential) {
        member.addPasswordCredential(credential);
    }

    @Override
    public void addProviderAccount(final @NonNull Member member, final @NonNull ProviderAccount providerAccount) {
        member.addProviderAccount(providerAccount);
    }

    @Override
    public void enableDiscordNotification(
            final @NonNull Member member,
            final @NonNull ProviderAccount discordProviderAccount,
            final @NonNull NotificationSettings notificationSettings) {

        member.enableDiscordNotification(discordProviderAccount, notificationSettings);
    }
}
