package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.entity.Promotion;
import kr.system.reselling.shoes.service.product.domain.valueobject.PromotionId;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PromotionRepository {

    @NonNull Optional<Promotion> findById(@NonNull PromotionId id);

    @NonNull List<Promotion> findAllByIds(@NonNull Collection<PromotionId> ids);

    @NonNull List<Promotion> findPolicies(@NonNull String marketCode);

    @NonNull List<Promotion> findAll(@NonNull String marketCode);

    void saveAll(@NonNull List<Promotion> promotions);

    @NonNull Promotion save(@NonNull Promotion promotion);
}
