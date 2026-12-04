package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ProductId;

public record PromotionId(@NonNull String marketCode, @NonNull String source, @NonNull String code) {

    public static @NonNull PromotionId coupon(
            final @NonNull String marketCode,
            final @NonNull String couponCode) {
        return new PromotionId(marketCode, "COUPON", couponCode);
    }

    public static @NonNull PromotionId payment(
            final @NonNull String marketCode,
            final @NonNull String promotionCode) {
        return new PromotionId(marketCode, "PAYMENT", promotionCode);
    }

    public static @NonNull PromotionId policy(
            final @NonNull String marketCode,
            final @NonNull String policyCode) {
        return new PromotionId(marketCode, "POLICY", policyCode);
    }

    public static @NonNull PromotionId product(
            final @NonNull String marketCode,
            final @NonNull ProductId productId,
            final @NonNull String benefitCode) {
        return new PromotionId(
                marketCode,
                "PRODUCT",
                productId.getValue() + ":" + benefitCode);
    }
}
