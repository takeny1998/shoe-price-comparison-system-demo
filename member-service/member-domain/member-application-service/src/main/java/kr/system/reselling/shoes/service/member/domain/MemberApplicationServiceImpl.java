package kr.system.reselling.shoes.service.member.domain;

import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.event.MemberRegisteredEvent;
import kr.system.reselling.shoes.service.member.domain.exception.DiscordNotificationAuthorizationRequiredException;
import kr.system.reselling.shoes.service.member.domain.exception.MemberDomainException;
import kr.system.reselling.shoes.service.member.domain.exception.MemberNotFoundException;
import kr.system.reselling.shoes.service.member.domain.mapper.MemberDataMapper;
import kr.system.reselling.shoes.service.member.domain.model.discord.DiscordDeliveryTarget;
import kr.system.reselling.shoes.service.member.domain.outbox.scheduler.subscriptionchannel.SubscriptionChannelOutboxHelper;
import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService;
import kr.system.reselling.shoes.service.member.domain.ports.output.discord.DiscordNotificationProvisioningPort;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.DiscordDeliveryTargetRepository;
import kr.system.reselling.shoes.service.member.domain.ports.output.repository.MemberRepository;
import kr.system.reselling.shoes.service.member.domain.ports.output.security.PasswordEncodingPort;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import kr.system.reselling.shoes.service.member.domain.valueobject.ProviderAccount;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.UUID;


@Service
@Validated
@RequiredArgsConstructor
public class MemberApplicationServiceImpl implements MemberApplicationService {

    private final MemberRepository memberRepository;

    private final MemberDomainService memberDomainService;

    private final MemberDataMapper memberDataMapper;

    private final PasswordEncodingPort passwordEncodingPort;

    private final SubscriptionChannelOutboxHelper subscriptionChannelOutboxHelper;

    private final DiscordDeliveryTargetRepository
            discordDeliveryTargetRepository;

    private final DiscordNotificationProvisioningPort
            discordNotificationProvisioningPort;

    @Override
    @Transactional
    public @NonNull MemberRegisteredResult register(final @NonNull RegisterByPasswordCredentialCommand command) {
        checkEmailExist(command.email());
        final String encodedPassword = passwordEncodingPort.encode(command.password());
        final Member member = memberDataMapper.toMember(command, encodedPassword);
        final MemberRegisteredEvent registeredEvent = memberDomainService.register(member);

        memberRepository.save(member);
        return memberDataMapper.toRegisteredResult(registeredEvent);
    }

    @Override
    @Transactional(readOnly = true)
    public @NonNull MemberFindResult find(final @NonNull UUID memberId) {
        final Member member = memberRepository.findById(new MemberId(memberId))
                .orElseThrow(() -> new MemberNotFoundException("Member not found: %s".formatted(memberId)));
        return memberDataMapper.toFindResult(member);
    }

    @Override
    @Transactional
    public void updateAvailablePaymentMethods(
        final @NonNull UpdateAvailablePaymentMethodsCommand command) {
        final Member member =
                findMember(command.memberId());

        final NotificationSettings notificationSettings =
                memberDataMapper.toNotificationSettings(
                        member.getNotificationSettings(),
                        command);

        member.replaceNotificationSettings(
                notificationSettings);

        memberRepository.save(member);
    }

    @Override
    @Transactional
    public void updateMusinsaBenefitPreferences(
            final @NonNull UpdateMusinsaBenefitPreferencesCommand command) {
        final Member member =
                findMember(command.memberId());

        final NotificationSettings notificationSettings =
                memberDataMapper.toNotificationSettings(
                        member.getNotificationSettings(),
                        command);

        member.replaceNotificationSettings(
                notificationSettings);

        memberRepository.save(member);
    }

    @Override
    @Transactional
    public void updateMinimumProfit(final @NonNull UpdateMinimumProfitCommand command) {
        final Member member = findMember(command.memberId());

        member.replaceNotificationSettings(
                member.getNotificationSettings()
                        .withMinimumProfit(command.minimumProfit()));

        memberRepository.save(member);
    }

    @Override
    @Transactional
    public @NonNull MemberRegisteredResult register(final @NonNull RegisterByProviderAccountCommand command) {
        checkProviderAccountExist(command.issuer(), command.subject());
        checkEmailExist(command.email());
        final Member member = memberDataMapper.toMember(command);

        final MemberRegisteredEvent registeredEvent = memberDomainService.register(member);
        memberRepository.save(registeredEvent.getMember());

        return memberDataMapper.toRegisteredResult(registeredEvent);
    }

    @Override
    @Transactional
    public void linkProviderAccount(final @NonNull LinkProviderAccountCommand command) {
        final Member member = findMember(command.memberId());
        final Member boundMember = memberRepository.findByProviderAccount(command.issuer(), command.subject())
                .orElse(null);
        if (boundMember != null && !boundMember.getId().equals(member.getId())) {
            throw new MemberDomainException("이미 다른 Member에 연결된 ProviderAccount입니다.");
        }

        final ProviderAccount providerAccount = memberDataMapper.toProviderAccount(command);
        memberDomainService.addProviderAccount(member, providerAccount);

        memberRepository.save(member);
    }

    @Override
    @Transactional
    public void completeDiscordNotificationAuthorization(
            final @NonNull CompleteDiscordNotificationAuthorizationCommand command) {

        final Member member = findMember(command.memberId());

        final DiscordNotificationProvisioningPort
                .DiscordAuthorization authorization =
                discordNotificationProvisioningPort
                        .exchangeAuthorizationCode(
                                command.code(),
                                command.redirectUri()
                        );

        final ProviderAccount providerAccount =
                memberDataMapper
                        .toDiscordProviderAccount(
                                authorization.discordUserId()
                        );

        final NotificationSettings notificationSettings =
                memberDataMapper.toNotificationSettings(
                        member.getNotificationSettings(),
                        NotificationChannel.DISCORD,
                        true);

        memberDomainService
                .enableDiscordNotification(
                        member,
                        providerAccount,
                        notificationSettings
                );

        final DiscordDeliveryTarget target =
                discordNotificationProvisioningPort
                        .provision(
                                member.getId(),
                                authorization
                        );

        discordDeliveryTargetRepository.save(target);

        memberRepository.save(member);

        subscriptionChannelOutboxHelper
                .saveSubscriptionChannelOutboxMessage(
                        memberDataMapper
                                .toSubscriptionChannelPayload(
                                        member,
                                        NotificationChannel.DISCORD
                                ),
                        OutboxStatus.STARTED,
                        UUID.randomUUID()
                );
    }

    @Override
    @Transactional
    public void updateNotificationPreference(final @NonNull UpdateNotificationPreferenceCommand command) {
        final Member member = findMember(command.memberId());

        if (command.channel()
                == NotificationChannel.DISCORD
                && command.enabled()) {

            final DiscordDeliveryTarget target =
                    discordDeliveryTargetRepository
                            .findByMemberId(member.getId())
                            .orElseThrow(() ->
                                    new DiscordNotificationAuthorizationRequiredException(
                                            member.getId()
                                    ));

            final ProviderAccount providerAccount =
                    memberDataMapper
                            .toDiscordProviderAccount(
                                    target.discordUserId()
                            );

            final NotificationSettings notificationSettings =
                    memberDataMapper.toNotificationSettings(
                            member.getNotificationSettings(),
                            NotificationChannel.DISCORD,
                            true);

            memberDomainService
                    .enableDiscordNotification(
                            member,
                            providerAccount,
                            notificationSettings
                    );

            memberRepository.save(member);

            subscriptionChannelOutboxHelper
                    .saveSubscriptionChannelOutboxMessage(
                            memberDataMapper
                                    .toSubscriptionChannelPayload(
                                            member,
                                            NotificationChannel.DISCORD
                                    ),
                            OutboxStatus.STARTED,
                            UUID.randomUUID()
                    );

            return;
        }

        final NotificationSettings notificationSettings =
                memberDataMapper.toNotificationSettings(
                        member.getNotificationSettings(),
                        command.channel(),
                        command.enabled());

        member.updateNotificationSubscription(
                command.channel(),
                command.enabled(),
                notificationSettings);

        memberRepository.save(member);
    }

    private void checkEmailExist(final @NonNull String email) {
        if (memberRepository.existsByEmail(email.trim())) {
            throw new MemberDomainException("이미 가입된 email입니다. email=%s".formatted(email));
        }
    }

    private void checkProviderAccountExist(final @NonNull String issuer, final @NonNull String subject) {
        if (memberRepository.findByProviderAccount(issuer, subject).isPresent()) {
            throw new MemberDomainException("이미 Member에 연결된 ProviderAccount입니다.");
        }
    }

    private @NonNull Member findMember(final @NonNull UUID memberId) {
        return memberRepository
                .findById(new MemberId(memberId))
                .orElseThrow(() -> new MemberNotFoundException("Member를 찾을 수 없습니다. memberId=%s".formatted(memberId)));
    }
}
