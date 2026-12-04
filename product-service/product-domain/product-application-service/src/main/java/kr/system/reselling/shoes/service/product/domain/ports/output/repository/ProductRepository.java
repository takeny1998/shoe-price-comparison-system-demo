package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ProductId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.domain.valueobject.TradeType;
import kr.system.reselling.shoes.service.product.domain.entity.Product;

import java.util.Optional;
import java.util.List;

public interface ProductRepository {

    @NonNull Optional<Product> findById(@NonNull ProductId productId);

    @NonNull List<Product> findAllByIds(@NonNull List<ProductId> productIds);

    @NonNull Optional<Product> findByIdForUpdate(@NonNull ProductId productId);

    @NonNull Optional<Product> findByMarketForUpdate(@NonNull ProductMarketId marketId, @NonNull TradeType tradeType);

    @NonNull Optional<Product> findByMarket(@NonNull ProductMarketId marketId, @NonNull TradeType tradeType);

    @NonNull Product insert(@NonNull Product product);

    @NonNull Product save(@NonNull Product product);

    void saveAll(@NonNull List<Product> products);
}
