package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

public class PaymentPromotionId extends BaseIdentifier<String> {

    private final String marketCode;
    private final String promotionCode;

    public PaymentPromotionId(final @NonNull String marketCode,
                              final @NonNull String promotionCode) {
        super(marketCode + ":" + promotionCode);
        this.marketCode = marketCode;
        this.promotionCode = promotionCode;
    }

    public String marketCode() {
        return marketCode;
    }

    public String promotionCode() {
        return promotionCode;
    }
}
