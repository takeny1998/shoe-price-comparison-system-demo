package demo.collection.dataaccess.repository;

import demo.collection.dataaccess.entity.ProductEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import demo.common.domain.valueobject.TradeType;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {
    Optional<ProductEntity> findByMarketCodeAndMarketProductCodeAndTradeType(String marketCode, String marketProductCode, TradeType tradeType);
}
