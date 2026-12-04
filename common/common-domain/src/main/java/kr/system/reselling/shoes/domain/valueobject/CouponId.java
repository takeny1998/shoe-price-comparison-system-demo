package kr.system.reselling.shoes.domain.valueobject;

import org.jspecify.annotations.NonNull;

public class CouponId extends BaseIdentifier<String> {

    private final String marketCode;
    private final String couponCode;

    public CouponId(final @NonNull String marketCode, final @NonNull String couponCode) {
        super(marketCode + ":" + couponCode);
        this.marketCode = marketCode;
        this.couponCode = couponCode;
    }

    public String marketCode() {
        return marketCode;
    }

    public String couponCode() {
        return couponCode;
    }
}
