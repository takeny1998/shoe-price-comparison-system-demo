package kr.system.reselling.shoes.service.product.domain.ports.input.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.BenefitType;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.OptionMetadataCandidate;
import kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata.ProductMetadata;
import lombok.Builder;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.HashSet;
import java.util.Set;
import java.util.Optional;
import java.util.UUID;

public interface ProductApplicationService {

    @NonNull Optional<CollectionReceipt> collect(@NotNull @Valid @NonNull CollectionCommand command);

    record CollectionReceipt(
            @NonNull UUID productId,
            @NonNull UUID observationId,
            @NonNull List<UUID> observationOptionIds) {
        public CollectionReceipt {
            observationOptionIds = List.copyOf(observationOptionIds);
        }
    }

    @Builder
    record CollectionCommand(
            @NotNull @NonNull UUID flowId,
            @NotNull @Valid @NonNull CreateCommand createCommand
    ) { }

    @Builder
    record CreateCommand(
            @NotBlank @NonNull String marketCode,
            @NotBlank @NonNull String marketProductCode,
            @NotNull @NonNull BrandCode brandCode,
            @NotNull @NonNull Boolean inStock,
            @NotNull @NonNull Instant observedAt,
            @NotNull @NonNull Instant validUntil,
            @NotNull @NonNull List<@NotNull @Valid Option> options,
            @NotNull @Valid @NonNull MarketProductInput marketProduct
    ) {
        @AssertTrue(message = "marketCode, variant and option prices must be compatible")
        public boolean isValidMarketProductInput() {
            if (marketCode == null || marketProduct == null || options == null) {
                return true;
            }
            if ("MUSINSA".equals(marketCode)) {
                return marketProduct instanceof MusinsaMarketProductInput
                        && options.stream().allMatch(option -> option == null
                                || option.basePrice() != null);
            }
            if ("POIZON".equals(marketCode)) {
                return marketProduct instanceof PoizonMarketProductInput;
            }
            return false;
        }

        public sealed interface MarketProductInput
                permits MusinsaMarketProductInput, PoizonMarketProductInput { }

        @Builder
        public record MusinsaMarketProductInput(
                @NotNull @NonNull Boolean isLimitedDc,
                @NotNull @NonNull Boolean isOutlet,
                @NotNull @NonNull Boolean isDrop,
                @NotNull @NonNull Money additionalEarningAmount,
                @NotNull @NonNull Money extraDiscountAmount,
                @NotNull @NonNull List<@NotNull @Valid MarketCouponInput> coupons,
                @NotNull @NonNull List<@NotNull @Valid MarketPaymentPromotionInput> paymentPromotions
        ) implements MarketProductInput {
            @AssertTrue(message = "additionalEarningAmount must be non-negative")
            public boolean isValidAdditionalEarningAmount() {
                return isNonNegative(additionalEarningAmount);
            }

            @AssertTrue(message = "extraDiscountAmount must be non-negative")
            public boolean isValidExtraDiscountAmount() {
                return isNonNegative(extraDiscountAmount);
            }

            @AssertTrue(message = "coupon and promotion identities must be unique")
            public boolean isValidBenefitInputs() {
                if (coupons == null || paymentPromotions == null) {
                    return true;
                }
                final Set<String> couponCodes = new HashSet<>();
                for (final MarketCouponInput coupon : coupons) {
                    if (coupon != null && !couponCodes.add(coupon.couponCode())) return false;
                }
                final Set<String> promotionCodes = new HashSet<>();
                for (final MarketPaymentPromotionInput promotion : paymentPromotions) {
                    if (promotion != null && !promotionCodes.add(promotion.promotionCode())) return false;
                }
                return true;
            }
        }

        @Builder
        public record PoizonMarketProductInput() implements MarketProductInput { }

        @Builder
        public record Option(
                @NotBlank @NonNull String articleText,
                @NotBlank @NonNull String sizeText,
                @Nullable Money basePrice,
                @NotNull @Nullable Boolean inStock,
                @Nullable Boolean gradeDiscountEligible
        ) {
            @AssertTrue(message = "basePrice must be null or non-negative")
            public boolean isValidBasePrice() {
                return basePrice == null || isNonNegative(basePrice);
            }
        }

        @Builder
        public record MarketCouponInput(
                @NotBlank @NonNull String couponCode,
                @Nullable @Size(max = 1024) String couponName,

                @DecimalMin("0.0")
                @DecimalMax("100.0")
                @Digits(integer = 3, fraction = 6)
                @Nullable BigDecimal discountRate,

                @Nullable Money discountAmount,
                @Nullable Money maxDiscountAmount,
                @Nullable Money minPurchaseAmount,
                @Nullable Instant startDate,
                @Nullable Instant endDate
        ) {
            @AssertTrue(message = "Coupon discount definition is invalid")
            public boolean isValidDiscountDefinition() {
                if ((discountRate == null) == (discountAmount == null)) {
                    return false;
                }
                if (discountRate != null && maxDiscountAmount == null) {
                    return false;
                }
                return isValidOptionalMoney(discountAmount)
                        && isValidOptionalMoney(maxDiscountAmount)
                        && isValidOptionalMoney(minPurchaseAmount)
                        && (startDate == null
                        || endDate == null
                        || !startDate.isAfter(endDate));
            }

            private static boolean isValidOptionalMoney(final @Nullable Money money) {
                return money == null || money.getAmount().signum() >= 0;
            }
        }

        @Builder
        public record MarketPaymentPromotionInput(
                @NotBlank @NonNull String promotionCode,
                @NotNull @Valid ProductApplicationService.@NonNull PaymentMethod paymentMethod,
                @NotNull @NonNull Money discountAmount,
                @Nullable Money minAmount,
                @NotNull @NonNull Boolean isApplicable,
                @Nullable Instant startDate,
                @Nullable Instant endDate
        ) {
            @AssertTrue(message = "discount and min amount must be non-negative and dates ordered")
            public boolean isValidPromotionValues() {
                return isNonNegative(discountAmount)
                        && (minAmount == null || isNonNegative(minAmount))
                        && (startDate == null || endDate == null || !startDate.isAfter(endDate));
            }
        }

        private static boolean isNonNegative(final @Nullable Money money) {
            return money != null && money.getAmount().signum() >= 0;
        }
    }

    @Builder
    record PaymentMethod(
            @NotBlank @NonNull String categoryName,
            @Nullable String providerName
    ) {
        public PaymentMethod {
            if (providerName != null && providerName.isBlank()) {
                providerName = null;
            }
        }
    }

    @Builder
    record ObservationCreatedResult(
            @NotNull @NonNull UUID observationId,
            @NotNull @NonNull Instant observedAt,
            @NotNull @NonNull Instant createdAt
    ) { }

    @NonNull ObservationFindResult find(@NotNull @NonNull UUID observationId);

    @NonNull ProfitCalculationFindResult findProfitCalculation(@NotNull @NonNull UUID calculationId);

    @NonNull DiscordProfitDetail findDiscordProfitDetail(@NotNull @NonNull UUID calculationId);

    record DiscordProfitDetail(
            @NonNull ProfitCalculationFindResult calculation,
            @NonNull DiscordProductTarget buyingProduct,
            @NonNull DiscordProductTarget sellingProduct,
            @NonNull List<ProductMetadata> productMetadata,
            @NonNull List<OptionMetadataCandidate> sellingOptionCandidates) { }

    record DiscordProductTarget(
            @NonNull ProductId productId,
            @NonNull ProductMarketId marketId) { }

    record ProfitCalculationFindResult(
            @NonNull UUID articleId,
            @NonNull UUID sizeId,
            @NonNull ProfitCalculationStatus status,
            @Nullable BigDecimal baseBuyingPrice,
            @Nullable BigDecimal buyingPrice,
            @Nullable BigDecimal sellingPrice,
            @NonNull List<BenefitResult> benefits) { }

    record BenefitResult(
            @NonNull BenefitType type,
            @NonNull BigDecimal amount,
            @Nullable String referenceCode,
            @Nullable String promotionName,
            @Nullable PaymentMethod paymentMethod) { }

    @NonNull List<ObservationFindResult> findAllByResolutionIds(
            @NotEmpty @NonNull List<@NotNull UUID> resolutionIds);

    @NonNull IntegrationFormResult getIntegrationForm(@NotNull @NonNull UUID productId);

    record IntegrationFormResult(
            @NotNull @NonNull UUID observationId,
            long revision,
            @NotBlank @NonNull String marketCode,
            @NotBlank @NonNull String marketProductCode,
            @NotNull @NonNull TradeType tradeType,
            @NotNull @NonNull Instant observedAt,
            @NotNull @NonNull Instant validUntil,
            @NotNull @NonNull List<@NotNull IntegrationFormLine> lines
    ) {
        public IntegrationFormResult {
            lines = List.copyOf(lines);
        }
    }

    record IntegrationFormLine(
            @NotNull @NonNull UUID articleEntryId,
            @NotNull @NonNull List<@NotNull UUID> sizeEntryIds,
            @Nullable BigDecimal sellingPrice,
            @Nullable BigDecimal buyingPrice
    ) {
        public IntegrationFormLine {
            sizeEntryIds = List.copyOf(sizeEntryIds);
        }
    }

    @Builder
    record ObservationFindResult(
            @NonNull UUID observationId,
            @NonNull UUID productId,
            @NonNull BrandCode brandCode,
            @NonNull Instant observedAt,
            @NonNull Instant validUntil,
            @NonNull Instant createdAt,
            long revision,
            @NonNull MarketProductResult marketProduct,
            @NonNull List<Option> options
    ) { }

    record MarketProductResult(
            @NonNull String marketCode,
            @NonNull String marketProductCode,
            @NonNull TradeType tradeType) { }

    @Builder
    record Option(
            @NonNull UUID observationOptionId,
            @NonNull UUID articleResolutionId,
            @NonNull UUID sizeResolutionId,
            @Nullable BigDecimal calculatedPrice,
            @Nullable Boolean inStock
        ) { }

}
