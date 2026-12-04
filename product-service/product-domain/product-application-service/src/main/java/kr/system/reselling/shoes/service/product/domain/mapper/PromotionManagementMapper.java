package kr.system.reselling.shoes.service.product.domain.mapper;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.entity.CouponPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.PaymentPromotion;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.AmountKind;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.BenefitInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.BenefitKind;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.ConditionInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.ConditionKind;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.CouponGroupInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.CouponGroupResult;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.PromotionInput;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.PromotionKind;
import kr.system.reselling.shoes.service.product.domain.ports.input.service.MarketApplicationService.ManagedPromotionResult;
import kr.system.reselling.shoes.service.product.domain.valueobject.AmountRule;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupId;
import kr.system.reselling.shoes.service.product.domain.valueobject.DiscountBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.EarningBenefit;
import kr.system.reselling.shoes.service.product.domain.valueobject.FixedAmount;
import kr.system.reselling.shoes.service.product.domain.valueobject.GradeCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.MinimumAmountCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.PaymentCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.PercentageAmount;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import kr.system.reselling.shoes.service.product.domain.valueobject.TimeCondition;
import kr.system.reselling.shoes.service.product.domain.valueobject.TimeRange;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Component
public class PromotionManagementMapper {

    public @NonNull Promotion toDomain(final @NonNull PromotionInput input) {
        final PromotionId id = switch (input.kind()) {
            case PROMOTION, PAYMENT -> PromotionId.policy(input.marketCode(), input.code());
            case COUPON -> PromotionId.coupon(input.marketCode(), input.code());
        };
        final List<PromotionCondition> conditions = input.conditions().stream()
                .map(this::toCondition)
                .toList();
        final var benefit = toBenefit(input.benefit());
        return switch (input.kind()) {
            case PROMOTION -> Promotion.builder()
                    .id(id)
                    .name(input.name())
                    .conditions(conditions)
                    .benefit(benefit)
                    .build();
            case COUPON -> CouponPromotion.builder()
                    .id(id)
                    .name(input.name())
                    .conditions(conditions)
                    .benefit(benefit)
                    .build();
            case PAYMENT -> PaymentPromotion.builder()
                    .id(id)
                    .name(input.name())
                    .conditions(conditions)
                    .benefit(benefit)
                    .build();
        };
    }

    public @NonNull ManagedPromotionResult toResult(final @NonNull Promotion promotion) {
        final PromotionKind kind = promotion instanceof CouponPromotion
                ? PromotionKind.COUPON
                : promotion instanceof PaymentPromotion
                        ? PromotionKind.PAYMENT
                        : PromotionKind.PROMOTION;
        return new ManagedPromotionResult(
                promotion.getId().code(),
                promotion.getName(),
                kind,
                toBenefitInput(promotion.getBenefit()),
                promotion.getConditions().stream().map(this::toConditionInput).toList());
    }

    public @NonNull CouponGroup newCouponGroup(final @NonNull CouponGroupInput input) {
        return CouponGroup.builder()
                .name(input.name())
                .priority(input.priority())
                .policy(input.policy())
                .couponIds(input.couponCodes().stream()
                        .map(code -> PromotionId.coupon(input.marketCode(), code))
                        .toList())
                .build();
    }

    public @NonNull CouponGroup updatedCouponGroup(
            final @NonNull CouponGroup existing,
            final @NonNull CouponGroupInput input) {
        return CouponGroup.builder()
                .id(existing.getId())
                .createdAt(existing.getCreatedAt())
                .name(input.name())
                .priority(input.priority())
                .policy(input.policy())
                .couponIds(input.couponCodes().stream()
                        .map(code -> PromotionId.coupon(input.marketCode(), code))
                        .toList())
                .build();
    }

    public @NonNull CouponGroupResult toResult(final @NonNull CouponGroup group) {
        final String marketCode = group.getCouponIds().get(0).marketCode();
        return new CouponGroupResult(
                group.getId().getValue(),
                marketCode,
                group.getName(),
                group.getPriority(),
                group.getPolicy(),
                group.getCouponIds().stream().map(PromotionId::code).toList());
    }

    private @NonNull PromotionCondition toCondition(final @NonNull ConditionInput input) {
        return switch (input.kind()) {
            case GRADE -> new GradeCondition(input.gradeLevel());
            case PAYMENT -> new PaymentCondition(
                    new PaymentMethod(input.categoryName(), input.providerName()));
            case MINIMUM_AMOUNT -> new MinimumAmountCondition(
                    new Money(input.minimumAmount()));
            case TIME -> new TimeCondition(new TimeRange(input.start(), input.end()));
        };
    }

    private @NonNull ConditionInput toConditionInput(final @NonNull PromotionCondition condition) {
        if (condition instanceof GradeCondition grade) {
            return new ConditionInput(ConditionKind.GRADE, grade.gradeLevel(),
                    null, null, null, null, null);
        }
        if (condition instanceof PaymentCondition payment) {
            return new ConditionInput(ConditionKind.PAYMENT, null,
                    payment.paymentMethod().categoryName(),
                    payment.paymentMethod().providerName(), null, null, null);
        }
        if (condition instanceof MinimumAmountCondition minimum) {
            return new ConditionInput(ConditionKind.MINIMUM_AMOUNT, null,
                    null, null, minimum.minimumAmount().getAmount(), null, null);
        }
        final TimeRange range = ((TimeCondition) condition).range();
        return new ConditionInput(ConditionKind.TIME, null,
                null, null, null, range.start(), range.end());
    }

    private kr.system.reselling.shoes.service.product.domain.valueobject.Benefit toBenefit(
            final @NonNull BenefitInput input) {
        final AmountRule amountRule = switch (input.amountKind()) {
            case FIXED -> new FixedAmount(new Money(input.amount()));
            case PERCENTAGE -> new PercentageAmount(
                    input.rate(),
                    input.maximumAmount() == null ? null : new Money(input.maximumAmount()),
                    new Money(input.roundingUnit()));
        };
        return switch (input.kind()) {
            case DISCOUNT -> new DiscountBenefit(amountRule);
            case EARNING -> new EarningBenefit(amountRule);
        };
    }

    private @NonNull BenefitInput toBenefitInput(
            final kr.system.reselling.shoes.service.product.domain.valueobject.@NonNull Benefit benefit) {
        final BenefitKind kind = benefit instanceof EarningBenefit
                ? BenefitKind.EARNING
                : BenefitKind.DISCOUNT;
        final AmountRule amountRule = benefit instanceof EarningBenefit earning
                ? earning.amountRule()
                : ((DiscountBenefit) benefit).amountRule();
        if (amountRule instanceof FixedAmount fixed) {
            return new BenefitInput(kind, AmountKind.FIXED,
                    fixed.amount().getAmount(), null, null, null);
        }
        final PercentageAmount percentage = (PercentageAmount) amountRule;
        return new BenefitInput(kind, AmountKind.PERCENTAGE, null,
                percentage.rate(),
                percentage.maxAmount() == null ? null : percentage.maxAmount().getAmount(),
                percentage.roundingUnit().getAmount());
    }
}
