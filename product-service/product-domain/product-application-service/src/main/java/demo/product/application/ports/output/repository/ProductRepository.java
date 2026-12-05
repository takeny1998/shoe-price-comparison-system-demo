package demo.product.application.ports.output.repository;

import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.ProductMarketId;
import demo.product.domain.entity.Product;
import demo.product.domain.valueobject.ProductId;

import java.util.List;
import java.util.Optional;

public interface ProductRepository {
    Optional<Product> byMarket(ProductMarketId market);
    Optional<Product> byId(ProductId id);
    BindingText bindingText(ProductId id);
    List<Product> byBinding(BindingText text);
}
