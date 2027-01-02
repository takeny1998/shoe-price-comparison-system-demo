package demo.market.dataaccess.item.repository;

import demo.market.dataaccess.item.entity.ItemEntity;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemJpaRepository extends JpaRepository<ItemEntity, UUID> {
    @Query("""
            select i.price from ItemEntity i
            where i.productId = :productId and i.itemId = :itemId and i.active = true
            """)
    Optional<BigDecimal> findActivePrice(@Param("productId") UUID productId, @Param("itemId") UUID itemId);

    List<ItemEntity> findAllByProductId(UUID productId);

    // 같은 수집의 식별 차수는 달라져도 수집 시각은 유지된다.
    @Query("""
            select i from ItemEntity i
            join UpdateEntity origin on origin.id = i.updateId
            where i.itemId in :itemIds
              and origin.status = demo.common.domain.valueobject.UpdateStatus.COMPLETED
              and i.collectedAt = (
                  select max(u.collectedAt) from UpdateEntity u
                  where u.productId = i.productId
                    and u.status in (demo.common.domain.valueobject.UpdateStatus.COMPLETED,
                                     demo.common.domain.valueobject.UpdateStatus.CANCELLED)
              )
            """)
    List<ItemEntity> findComparisonCandidates(@Param("itemIds") List<UUID> itemIds);
}
