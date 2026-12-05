package demo.product.dataaccess;

import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.product.application.ports.output.ProductRepository;
import demo.product.domain.entity.Product;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class MemoryProductRepository implements ProductRepository {
    private final ProductDataAccessMapper mapper = new ProductDataAccessMapper();
    private final Map<ProductId, ProductSnapshot> snapshots = new HashMap<>();

    @Override
    public Optional<Product> findById(final ProductId id) {
        return Optional.ofNullable(snapshots.get(id)).map(mapper::toDomain);
    }

    @Override
    public Optional<Product> findByMarket(final ProductMarketId market, final TradeType tradeType) {
        return snapshots.values().stream()
                .filter(snapshot -> snapshot.market().equals(market) && snapshot.tradeType() == tradeType)
                .findFirst()
                .map(mapper::toDomain);
    }

    @Override
    public void save(final Product product) {
        snapshots.put(product.id(), mapper.toSnapshot(product));
    }
}
