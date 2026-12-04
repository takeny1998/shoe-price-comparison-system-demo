package kr.system.reselling.shoes.service.member.domain.mapper;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.MemberRole;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.service.member.domain.entity.Member;
import kr.system.reselling.shoes.service.member.domain.event.MemberRegisteredEvent;
import kr.system.reselling.shoes.service.member.domain.valueobject.NotificationSettings;
import kr.system.reselling.shoes.service.member.domain.outbox.model.subscriptionchannel.SubscriptionChannelPayload;
import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService;
import kr.system.reselling.shoes.service.member.domain.ports.input.service.MemberApplicationService.*;
import kr.system.reselling.shoes.service.member.domain.valueobject.PasswordCredential;
import kr.system.reselling.shoes.service.member.domain.valueobject.ProviderAccount;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class MemberDataMapper {

    private static final String DISCORD_ISSUER =
            "https://discord.com";

    public @NonNull Member toMember(final @NonNull RegisterByPasswordCredentialCommand command, final @NonNull String encodedPassword) {
        return Member.builder()
                .email(command.email())
                .role(MemberRole.USER)
                .passwordCredential(PasswordCredential.builder()
                        .passwordHash(encodedPassword)
                        .build())
                .notificationSettings(
                        new NotificationSettings(
                                Map.of(),
                                List.of(),
                                null,
                                null,
                                false,
                                NotificationSettings.DEFAULT_MINIMUM_PROFIT))
                .build();
    }

    public @NonNull Member toMember(final @NonNull RegisterByProviderAccountCommand command) {
        return Member.builder()
                .email(command.email().trim())
                .role(MemberRole.USER)
                .providerAccounts(List.of(
                        ProviderAccount.builder()
                                .issuer(command.issuer())
                                .subject(command.subject())
                                .build()))
                .notificationSettings(
                        new NotificationSettings(
                                Map.of(),
                                List.of(),
                                null,
                                null,
                                false,
                                NotificationSettings.DEFAULT_MINIMUM_PROFIT))
                .build();
    }

    public @NonNull ProviderAccount toProviderAccount(final MemberApplicationService.@NonNull LinkProviderAccountCommand command) {
        return ProviderAccount.builder()
                .issuer(command.issuer())
                .subject(command.subject())
                .build();
    }

    public @NonNull ProviderAccount toDiscordProviderAccount(
            final @NonNull String discordUserId) {

        return ProviderAccount.builder()
                .issuer(DISCORD_ISSUER)
                .subject(discordUserId)
                .build();
    }

    public @NonNull MemberRegisteredResult toRegisteredResult(final @NonNull MemberRegisteredEvent event) {
        final Member member = event.getMember();

        return MemberRegisteredResult.builder()
                .memberId(member.getId().getValue())
                .email(member.getEmail())
                .createdAt(event.getCreatedAt())
                .build();
    }

    public @NonNull SubscriptionChannelPayload toSubscriptionChannelPayload(
            final @NonNull Member member,
            final @NonNull NotificationChannel channel) {

        return SubscriptionChannelPayload.builder()
                .memberId(member.getId().getValue())
                .channel(channel)
                .build();
    }

    public @NonNull NotificationSettings toNotificationSettings(
            final @NonNull NotificationSettings current,
            final @NonNull UpdateAvailablePaymentMethodsCommand command) {

        return new NotificationSettings(
                current.subscribedChannels(),
                command.paymentMethods().stream()
                        .map(method ->
                                new PaymentMethod(
                                        method.categoryName(),
                                        method.providerName()))
                        .toList(),
                current.gradeMarketCode(),
                current.gradeLevel(),
                current.includeEarningBenefits(),
                current.minimumProfit());
    }

    public @NonNull NotificationSettings toNotificationSettings(
            final @NonNull NotificationSettings current,
            final @NonNull UpdateMusinsaBenefitPreferencesCommand command) {

        final String gradeMarketCode = command.gradeLevel() == null
                ? null
                : command.marketCode();

        return new NotificationSettings(
                current.subscribedChannels(),
                current.availablePaymentMethods(),
                gradeMarketCode,
                command.gradeLevel(),
                command.includeEarningBenefits(),
                current.minimumProfit());
    }

    public @NonNull NotificationSettings toNotificationSettings(
            final @NonNull NotificationSettings current,
            final @NonNull NotificationChannel channel,
            final boolean subscribed) {

        final Map<NotificationChannel, Boolean> subscribedChannels =
                new LinkedHashMap<>(
                        current.subscribedChannels());

        subscribedChannels.put(
                channel,
                subscribed);

        return new NotificationSettings(
                subscribedChannels,
                current.availablePaymentMethods(),
                current.gradeMarketCode(),
                current.gradeLevel(),
                current.includeEarningBenefits(),
                current.minimumProfit());
    }

    public @NonNull MemberFindResult toFindResult(final @NonNull Member member) {
        final NotificationSettings settings = member.getNotificationSettings();
        return MemberFindResult.builder()
                .memberId(member.getId().getValue())
                .email(member.getEmail())
                .providerIssuers(member.getProviderAccounts().stream()
                        .map(ProviderAccount::getIssuer)
                        .distinct()
                        .sorted()
                        .toList())
                .notificationSettings(NotificationSettingsResult.builder()
                        .subscribedChannels(settings.subscribedChannels())
                        .availablePaymentMethods(settings.availablePaymentMethods().stream()
                                .map(method -> MemberApplicationService.PaymentMethodResult.builder()
                                        .categoryName(method.categoryName())
                                        .providerName(method.providerName())
                                        .build())
                                .toList())
                        .musinsaGradeLevel(settings.gradeLevel())
                        .includeEarningBenefits(settings.includeEarningBenefits())
                        .minimumProfit(settings.minimumProfit().getAmount())
                        .build())
                .build();
    }

}
