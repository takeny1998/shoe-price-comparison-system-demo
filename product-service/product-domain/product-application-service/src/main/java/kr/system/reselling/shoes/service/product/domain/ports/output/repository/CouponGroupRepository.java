package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.entity.CouponGroup;
import kr.system.reselling.shoes.service.product.domain.valueobject.CouponGroupId;

import java.util.List;
import java.util.Optional;

public interface CouponGroupRepository {

    @NonNull Optional<CouponGroup> findById(@NonNull CouponGroupId id);

    @NonNull List<CouponGroup> findAll();

    @NonNull CouponGroup save(@NonNull CouponGroup group);

    void delete(@NonNull CouponGroupId id);
}
