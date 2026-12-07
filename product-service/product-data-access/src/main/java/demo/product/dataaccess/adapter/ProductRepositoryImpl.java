package demo.product.dataaccess.adapter;

import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.application.ports.output.repository.ProductRepository;
import demo.product.dataaccess.mapper.ProductDataAccessMapper;
import demo.product.dataaccess.mapper.ProductDataAccessMapper.ProductSnapshot;
import demo.product.domain.entity.Product;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductRepositoryImpl implements ProductRepository {
    private final ProductMemoryTransaction transaction;
    private final ProductDataAccessMapper productMapper = new ProductDataAccessMapper();

    @Override
    public Optional<Product> findById(final ProductId id) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().products().get(id)).map(productMapper::toDomain);
        }
    }

    @Override
    public Optional<Product> findByMarket(final ProductMarketId market, final TradeType tradeType) {
        synchronized (transaction) {
            return transaction.state().products().values().stream()
                    .filter(snapshot -> snapshot.market().equals(market) && snapshot.tradeType() == tradeType)
                    .findFirst()
                    .map(productMapper::toDomain);
        }
    }

    @Override
    public void save(final Product product) {
        synchronized (transaction) {
            final ProductSnapshot snapshot = productMapper.toSnapshot(product);
            transaction.state().products().put(snapshot.id(), snapshot);
        }
    }
}
