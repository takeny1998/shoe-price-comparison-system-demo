package kr.system.reselling.shoes.service.product.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.BaseEntity;
import kr.system.reselling.shoes.domain.valueobject.ArticleVariant;
import kr.system.reselling.shoes.domain.valueobject.BenefitType;
import kr.system.reselling.shoes.domain.valueobject.Condition;
import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationOptionId;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.domain.valueobject.ProfitCalculationStatus;
import kr.system.reselling.shoes.service.product.domain.valueobject.ProfitCalculationId;
import kr.system.reselling.shoes.service.product.domain.event.ProfitCalculationEvent;
import kr.system.reselling.shoes.service.product.domain.pricing.MarketPriceResult;
import kr.system.reselling.shoes.service.product.domain.valueobject.GradeCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.PaymentCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.DiscountBenefit;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@SuperBuilder
public class ProfitCalculation extends BaseEntity<ProfitCalculationId> {

    private @Nullable ObservationId buyingObservationId;
    private @Nullable ObservationId sellingObservationId;
    private @NonNull ArticleVariant articleVariant;
    private @NonNull Condition condition;
    private @Nullable ProfitCalculationStatus status;
    private @Nullable Money buyingBasePrice;
    private @Nullable Money buyingPrice;
    private @Nullable Money sellingPrice;
    @Builder.Default
    private List<AppliedBenefit> appliedBenefits = List.of();
    @Builder.Default
    private List<ObservationOptionId> sellingOptionIds = List.of();
    @Builder.Default
    private List<String> failureMessages = List.of();
    private @Nullable Instant createdAt;

    public static @NonNull ProfitCalculation fromEvent(
            final @NonNull ProfitCalculationEvent event,
            final @NonNull Condition condition) {
        final MarketPriceResult buying = event.getBuyingPriceResult();
        final ProfitCalculation calculation = ProfitCalculation.builder()
                .buyingObservationId(event.getBuyingProduct().getCurrentObservationId())
                .sellingObservationId(event.getSellingProduct().getCurrentObservationId())
                .articleVariant(event.getArticleVariant())
                .condition(condition)
                .build();
        calculation.initialize(event.getCreatedAt());
        calculation.recordResult(
                event.getStatus(),
                buying == null ? null : buying.basePrice(),
                buying == null ? null : buying.price(),
                event.getSellingPrice(),
                buying == null ? List.of() : appliedBenefitsOf(buying),
                event.getSellingOptionIds(),
                event.getFailureMessages());
        return calculation;
    }

    public static @NonNull List<AppliedBenefit> appliedBenefitsOf(
            final @NonNull MarketPriceResult buying) {
        return buying.appliedPromotions().entrySet().stream()
                .map(entry -> {
                    final Promotion promotion = entry.getKey();
                    final boolean grade = promotion.getConditions().stream()
                            .anyMatch(GradeCondition.class::isInstance);
                    final PaymentMethod method = promotion.getConditions().stream()
                            .filter(PaymentCondition.class::isInstance)
                            .map(PaymentCondition.class::cast)
                            .map(PaymentCondition::paymentMethod)
                            .findFirst().orElse(null);
                    final BenefitType type;
                    if (promotion.getBenefit() instanceof DiscountBenefit) {
                        type = promotion instanceof CouponPromotion
                                ? BenefitType.COUPON_DISCOUNT
                                : promotion instanceof PaymentPromotion
                                        ? BenefitType.PAYMENT_DISCOUNT
                                        : grade ? BenefitType.GRADE_DISCOUNT
                                        : BenefitType.EXTRA_DISCOUNT;
                    } else if (grade) {
                        type = BenefitType.GRADE_EARNING;
                    } else if (promotion instanceof PaymentPromotion) {
                        type = BenefitType.PAYMENT_EARNING;
                    } else {
                        type = BenefitType.ADDITIONAL_EARNING;
                    }
                    final String referenceCode = grade
                            ? promotion.getConditions().stream()
                                    .filter(GradeCondition.class::isInstance)
                                    .map(GradeCondition.class::cast)
                                    .map(value -> Integer.toString(value.gradeLevel()))
                                    .findFirst().orElse(null)
                            : promotion.getId().code();
                    return new AppliedBenefit(
                            type, entry.getValue(), referenceCode, promotion.getName(), method);
                })
                .toList();
    }

    public void initialize(final @NonNull Instant at) {
        setId(new ProfitCalculationId(UUID.randomUUID()));
        this.createdAt = at;
    }

    public void recordResult(
            final @NonNull ProfitCalculationStatus status,
            final @Nullable Money buyingBasePrice,
            final @Nullable Money buyingPrice,
            final @Nullable Money sellingPrice,
            final @NonNull List<AppliedBenefit> appliedBenefits,
            final @NonNull List<ObservationOptionId> sellingOptionIds,
            final @NonNull List<String> failureMessages) {
        this.status = status;
        this.buyingBasePrice = buyingBasePrice;
        this.buyingPrice = buyingPrice;
        this.sellingPrice = sellingPrice;
        this.appliedBenefits = List.copyOf(appliedBenefits);
        this.sellingOptionIds = List.copyOf(sellingOptionIds);
        this.failureMessages = List.copyOf(failureMessages);
    }

    public @Nullable Money getProfit() {
        return status == ProfitCalculationStatus.COMPLETED
                ? sellingPrice.subtract(buyingPrice)
                : null;
    }

    public record AppliedBenefit(
            @NonNull BenefitType type,
            @NonNull Money amount,
            @Nullable String referenceCode,
            @Nullable String promotionName,
            @Nullable PaymentMethod paymentMethod) {
    }
}
