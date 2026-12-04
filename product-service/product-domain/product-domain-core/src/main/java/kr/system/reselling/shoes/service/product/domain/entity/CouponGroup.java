package kr.system.reselling.shoes.service.product.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupId;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupPolicy;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Getter
@SuperBuilder
public class CouponGroup extends AggregateRoot<CouponGroupId> {

    private final @NonNull String name;
    private final int priority;
    private @Nullable Instant createdAt;
    private final @NonNull CouponGroupPolicy policy;
    @lombok.Singular("couponId")
    private final List<PromotionId> couponIds;

    public boolean replaces(final @NonNull PromotionId id) {
        return policy == CouponGroupPolicy.REPLACE && couponIds.contains(id);
    }

    public void initialize(final @NonNull Instant at) {
        setId(new CouponGroupId(UUID.randomUUID()));
        createdAt = at;
    }
}
