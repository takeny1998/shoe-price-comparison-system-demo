package kr.system.reselling.shoes.service.product.domain.ports.input.service;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupPolicy;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface MarketApplicationService {

    @NonNull List<ManagedPromotionResult> findPromotions(@NotBlank @NonNull String marketCode);

    @NonNull ManagedPromotionResult createPromotion(@NotNull @Valid @NonNull PromotionInput input);

    @NonNull ManagedPromotionResult updatePromotion(
            @NotBlank @NonNull String promotionCode,
            @NotNull @Valid @NonNull PromotionInput input);

    enum PromotionKind {
        PROMOTION,
        COUPON,
        PAYMENT
    }

    enum ConditionKind {
        GRADE,
        PAYMENT,
        MINIMUM_AMOUNT,
        TIME
    }

    enum BenefitKind {
        DISCOUNT,
        EARNING
    }

    enum AmountKind {
        FIXED,
        PERCENTAGE
    }

    record PromotionInput(
            @NotBlank @NonNull String marketCode,
            @NotBlank @Pattern(regexp = "^[^/]+$") @NonNull String code,
            @NotBlank @Size(max = 1024) @NonNull String name,
            @NotNull @NonNull PromotionKind kind,
            @NotNull @Valid @NonNull BenefitInput benefit,
            @NotNull @NonNull List<@NotNull @Valid ConditionInput> conditions) {
    }

    record ConditionInput(
            @NotNull @NonNull ConditionKind kind,
            @Nullable Integer gradeLevel,
            @Size(max = 255) @Nullable String categoryName,
            @Size(max = 255) @Nullable String providerName,
            @DecimalMin("0") @Digits(integer = 17, fraction = 2) @Nullable BigDecimal minimumAmount,
            @Nullable Instant start,
            @Nullable Instant end) {

        @AssertTrue(message = "Promotion condition fields do not match the condition kind")
        @com.fasterxml.jackson.annotation.JsonIgnore
        public boolean isValidDefinition() {
            if (kind == null) {
                return false;
            }
            return switch (kind) {
                case GRADE -> gradeLevel != null
                        && categoryName == null && providerName == null
                        && minimumAmount == null && start == null && end == null;
                case PAYMENT -> categoryName != null && !categoryName.isBlank()
                        && gradeLevel == null && minimumAmount == null
                        && start == null && end == null;
                case MINIMUM_AMOUNT -> minimumAmount != null
                        && gradeLevel == null && categoryName == null && providerName == null
                        && start == null && end == null;
                case TIME -> (start != null || end != null)
                        && (start == null || end == null || !start.isAfter(end))
                        && gradeLevel == null && categoryName == null && providerName == null
                        && minimumAmount == null;
            };
        }
    }

    record BenefitInput(
            @NotNull @NonNull BenefitKind kind,
            @NotNull @NonNull AmountKind amountKind,
            @DecimalMin("0") @Digits(integer = 17, fraction = 2) @Nullable BigDecimal amount,
            @DecimalMin("0") @DecimalMax("100") @Digits(integer = 3, fraction = 6)
            @Nullable BigDecimal rate,
            @DecimalMin("0") @Digits(integer = 17, fraction = 2) @Nullable BigDecimal maximumAmount,
            @DecimalMin(value = "0", inclusive = false)
            @Digits(integer = 17, fraction = 2) @Nullable BigDecimal roundingUnit) {

        @AssertTrue(message = "Promotion benefit fields do not match the amount kind")
        @com.fasterxml.jackson.annotation.JsonIgnore
        public boolean isValidDefinition() {
            if (kind == null || amountKind == null) {
                return false;
            }
            return switch (amountKind) {
                case FIXED -> amount != null && rate == null
                        && maximumAmount == null && roundingUnit == null;
                case PERCENTAGE -> rate != null && amount == null
                        && roundingUnit != null;
            };
        }
    }

    record ManagedPromotionResult(
            @NonNull String promotionCode,
            @NonNull String name,
            @NonNull PromotionKind kind,
            @NonNull BenefitInput benefit,
            @NonNull List<ConditionInput> conditions) {
    }

    @NonNull List<CouponGroupResult> findCouponGroups(@NotBlank @NonNull String marketCode);

    @NonNull CouponGroupResult createCouponGroup(@NotNull @Valid @NonNull CouponGroupInput input);

    @NonNull CouponGroupResult updateCouponGroup(
            @NotNull @NonNull UUID couponGroupId,
            @NotNull @Valid @NonNull CouponGroupInput input);

    void deleteCouponGroup(@NotNull @NonNull UUID couponGroupId);

    record CouponGroupInput(
            @NotBlank @NonNull String marketCode,
            @NotBlank @Size(max = 1024) @NonNull String name,
            int priority,
            @NotNull @NonNull CouponGroupPolicy policy,
            @NotEmpty @NonNull List<@NotBlank @Size(max = 255) String> couponCodes) {

        @AssertTrue(message = "Coupon codes must be unique")
        @com.fasterxml.jackson.annotation.JsonIgnore
        public boolean isCouponCodesUnique() {
            return couponCodes == null
                    || couponCodes.stream().distinct().count() == couponCodes.size();
        }
    }

    record CouponGroupResult(
            @NonNull UUID couponGroupId,
            @NonNull String marketCode,
            @NonNull String name,
            int priority,
            @NonNull CouponGroupPolicy policy,
            @NonNull List<String> couponCodes) {
    }

    @NonNull List<Integer> findGrades(@NotBlank @NonNull String marketCode);

    @NonNull List<PaymentMethodResult> findPaymentMethods(@NonNull String marketCode);

    record PaymentMethodResult(
            @NonNull String categoryName,
            @Nullable String providerName) {
    }
}
