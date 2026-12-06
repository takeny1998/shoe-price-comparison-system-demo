package demo.product.application.ports.output.repository;

import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.domain.entity.Product;
import java.util.Optional;

public interface ProductRepository {
    Optional<Product> findById(ProductId id);

    Optional<Product> findByMarket(ProductMarketId market, TradeType tradeType);

    void save(Product product);
}
