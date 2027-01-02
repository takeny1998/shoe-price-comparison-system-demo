package demo.collection.application.ports.output.repository;

import demo.collection.domain.entity.Product;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import java.util.Optional;

public interface ProductRepository {
    Optional<Product> findById(ProductId id);

    Optional<Product> findByMarket(ProductMarketId marketId, TradeType tradeType);

    void save(Product product);
}
