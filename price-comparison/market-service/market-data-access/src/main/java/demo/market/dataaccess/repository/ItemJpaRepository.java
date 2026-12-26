package demo.market.dataaccess.repository;

import demo.market.dataaccess.entity.ItemEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ItemJpaRepository extends JpaRepository<ItemEntity, UUID> {
    List<ItemEntity> findAllByProductId(UUID productId);
    List<ItemEntity> findAllByItemIdIn(List<UUID> itemIds);
}
