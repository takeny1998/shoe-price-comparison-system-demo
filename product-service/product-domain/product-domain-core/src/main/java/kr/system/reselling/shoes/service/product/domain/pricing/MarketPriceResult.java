package kr.system.reselling.shoes.service.product.domain.pricing;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.valueobject.Money;
import kr.system.reselling.shoes.domain.valueobject.PaymentMethod;
import kr.system.reselling.shoes.service.product.domain.entity.Promotion;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record MarketPriceResult(
        @NonNull Money basePrice,
        @NonNull Money price,
        @NonNull Map<Promotion, Money> appliedPromotions,
        @Nullable PaymentMethod paymentMethod) {

    public MarketPriceResult {
        appliedPromotions = Collections.unmodifiableMap(
                new LinkedHashMap<>(appliedPromotions));
    }
}
