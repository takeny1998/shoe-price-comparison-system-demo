package demo.product.application.ports.output;

import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.product.domain.entity.Product;
import java.util.Optional;

public interface ProductRepository {
    Optional<Product> findById(ProductId id);

    Optional<Product> findByMarket(ProductMarketId market, TradeType tradeType);

    void save(Product product);
}
