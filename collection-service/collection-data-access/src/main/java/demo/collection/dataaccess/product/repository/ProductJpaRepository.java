package demo.collection.dataaccess.product.repository;

import demo.collection.dataaccess.product.entity.ProductEntity;
import demo.common.domain.valueobject.TradeType;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ProductJpaRepository extends JpaRepository<ProductEntity, UUID> {
    Optional<ProductEntity> findByMarketCodeAndMarketProductCodeAndTradeType(
            String marketCode, String marketProductCode, TradeType tradeType);
}
