package kr.system.reselling.shoes.service.member.domain.ports.input.service;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import lombok.Builder;

import java.net.URI;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.HashSet;
import java.util.Map;
import java.util.UUID;

public interface MemberApplicationService {


    @NonNull MemberRegisteredResult register(@NotNull @Valid MemberApplicationService.@NonNull RegisterByPasswordCredentialCommand command);

    @Builder
    record RegisterByPasswordCredentialCommand(
            @NotBlank @Email @Size(max = 320) @NonNull String email,
            @NotBlank @Size(max = 512) @NonNull String password
    ) { }

    @NonNull MemberRegisteredResult register(@NotNull @Valid MemberApplicationService.@NonNull RegisterByProviderAccountCommand command);

    @Builder
    record RegisterByProviderAccountCommand(
            @NotBlank @NonNull String issuer,
            @NotBlank @NonNull String subject,
            @NotBlank @Email @Size(max = 320) @NonNull String email
    ) { }

    @Builder
    record MemberRegisteredResult(
            @NotNull @NonNull UUID memberId,
            @NotBlank @NonNull String email,
            @NotNull @NonNull Instant createdAt
    ) { }

    @NonNull MemberFindResult find(@NotNull @NonNull UUID memberId);

    void updateAvailablePaymentMethods(
            @NotNull @Valid @NonNull UpdateAvailablePaymentMethodsCommand command);

    void updateMusinsaBenefitPreferences(
            @NotNull @Valid @NonNull UpdateMusinsaBenefitPreferencesCommand command);

    void updateMinimumProfit(
            @NotNull @Valid @NonNull UpdateMinimumProfitCommand command);

    @Builder
    record MemberFindResult(
            @NotNull @NonNull UUID memberId,
            @NotBlank @NonNull String email,
            @NotNull @NonNull List<String> providerIssuers,
            @NotNull @NonNull NotificationSettingsResult notificationSettings
    ) { }

    @Builder
    record NotificationSettingsResult(
            @NotNull @NonNull Map<NotificationChannel, Boolean> subscribedChannels,
            @NotNull @NonNull List<PaymentMethodResult> availablePaymentMethods,
            @Nullable Integer musinsaGradeLevel,
            boolean includeEarningBenefits,
            @NotNull @NonNull BigDecimal minimumProfit
    ) { }

    @Builder
    record PaymentMethodResult(
            @NonNull String categoryName,
            @Nullable String providerName
    ) { }

    @Builder
    record UpdateAvailablePaymentMethodsCommand(
            @NotNull @NonNull UUID memberId,
            @NotNull @NonNull List<@NotNull @Valid PaymentMethodInput> paymentMethods
    ) {
        @AssertTrue(
                message = "동일한 PaymentMethod를 중복 등록할 수 없습니다.")
        public boolean hasUniquePaymentMethods() {
            if (paymentMethods == null) {
                return true;
            }

            final var seen = new HashSet<PaymentMethodInput>();
            for (final PaymentMethodInput method : paymentMethods) {
                if (method != null && !seen.add(method)) return false;
            }

            return true;
        }
    }

    @Builder
    record UpdateMusinsaBenefitPreferencesCommand(
            @NotNull @NonNull UUID memberId,
            @NotBlank @NonNull String marketCode,
            @Nullable Integer gradeLevel,
            @NotNull @NonNull Boolean includeEarningBenefits
    ) {
    }

    record UpdateMinimumProfitCommand(
            @NotNull @NonNull UUID memberId,
            @NotNull @NonNull Money minimumProfit) {
    }

    @Builder
    record PaymentMethodInput(
            @NotBlank @NonNull String categoryName,
            @Nullable String providerName
    ) {
        public PaymentMethodInput {
            if (providerName != null && providerName.isBlank()) {
                providerName = null;
            }
        }
    }

    void linkProviderAccount(@NotNull @Valid MemberApplicationService.@NonNull LinkProviderAccountCommand command);

    @Builder
    record LinkProviderAccountCommand(
            @NotNull @NonNull UUID memberId,
            @NotBlank @NonNull String issuer,
            @NotBlank @NonNull String subject
    ) { }

    void completeDiscordNotificationAuthorization(
            @NotNull @Valid @NonNull CompleteDiscordNotificationAuthorizationCommand command);

    @Builder
    record CompleteDiscordNotificationAuthorizationCommand(
            @NotNull @NonNull UUID memberId,
            @NotBlank @NonNull String code,
            @NotNull @NonNull URI redirectUri
    ) {
    }

    void updateNotificationPreference(@NotNull @Valid @NonNull UpdateNotificationPreferenceCommand command);

    record UpdateNotificationPreferenceCommand(
            @NotNull @Nullable UUID memberId,
            @NotNull @Nullable NotificationChannel channel,
            @NotNull @NonNull Boolean enabled) {
        @Builder public UpdateNotificationPreferenceCommand { }
        public UpdateNotificationPreferenceCommand withTarget(final @NonNull UUID memberId, final @NonNull NotificationChannel channel) {
            return new UpdateNotificationPreferenceCommand(memberId, channel, enabled);
        }
    }


}
