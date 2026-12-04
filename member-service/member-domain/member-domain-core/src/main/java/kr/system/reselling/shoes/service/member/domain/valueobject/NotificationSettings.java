package kr.system.reselling.shoes.service.member.domain.valueobject;

import org.jspecify.annotations.Nullable;
import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public record NotificationSettings(
        @NonNull Map<NotificationChannel, Boolean> subscribedChannels,
        @NonNull List<PaymentMethod> availablePaymentMethods,
        @Nullable String gradeMarketCode,
        @Nullable Integer gradeLevel,
        boolean includeEarningBenefits,
        @NonNull Money minimumProfit) {

    public static final Money DEFAULT_MINIMUM_PROFIT =
            new Money(new BigDecimal("5000.00"));

    public NotificationSettings(
            final @NonNull Map<NotificationChannel, Boolean> subscribedChannels,
            final @NonNull List<PaymentMethod> availablePaymentMethods,
            final @Nullable String gradeMarketCode,
            final @Nullable Integer gradeLevel,
            final boolean includeEarningBenefits,
            final @Nullable Money minimumProfit) {
        this.subscribedChannels = subscribedChannels;
        this.availablePaymentMethods = availablePaymentMethods;
        this.gradeMarketCode = gradeMarketCode;
        this.gradeLevel = gradeLevel;
        this.includeEarningBenefits = includeEarningBenefits;
        this.minimumProfit = minimumProfit == null ? DEFAULT_MINIMUM_PROFIT : minimumProfit;
        if (this.minimumProfit.getAmount().signum() < 0) {
            throw new IllegalArgumentException("minimumProfit < 0");
        }
    }

    public boolean isSubscribed(
            final @NonNull NotificationChannel channel) {

        return Boolean.TRUE.equals(
                subscribedChannels.get(channel));
    }

    public @NonNull NotificationSettings withMinimumProfit(final @NonNull Money amount) {
        return new NotificationSettings(
                subscribedChannels,
                availablePaymentMethods,
                gradeMarketCode,
                gradeLevel,
                includeEarningBenefits,
                amount);
    }

}
