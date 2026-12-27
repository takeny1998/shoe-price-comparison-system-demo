package demo.market.dataaccess.repository;

import demo.market.dataaccess.entity.ItemEntity;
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
    List<ItemEntity> findAllByItemIdIn(List<UUID> itemIds);
}
