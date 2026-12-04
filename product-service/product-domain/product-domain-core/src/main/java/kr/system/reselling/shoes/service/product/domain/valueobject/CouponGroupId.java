package kr.system.reselling.shoes.service.product.domain.valueobject;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.BaseIdentifier;

import java.util.UUID;

public final class CouponGroupId extends BaseIdentifier<UUID> {

    public CouponGroupId(final @NonNull UUID value) {
        super(value);
    }
}
