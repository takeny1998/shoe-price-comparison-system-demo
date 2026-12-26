package demo.collection.dataaccess.adapter;

import demo.collection.application.ports.output.repository.ProductRepository;
import demo.collection.dataaccess.entity.ProductEntity;
import demo.collection.dataaccess.mapper.ProductDataAccessMapper;
import demo.collection.domain.entity.Product;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ProductRepositoryImpl implements ProductRepository {
    private final CollectionMemoryTransaction transaction;
    private final ProductDataAccessMapper mapper;

    @Override
    public Optional<Product> findById(final ProductId id) {
        return Optional.ofNullable(transaction.state().products().get(id)).map(mapper::toDomain);
    }

    @Override
    public Optional<Product> findByMarket(final ProductMarketId marketId, final TradeType tradeType) {
        for (final ProductEntity entity : transaction.state().products().values()) {
            if (entity.marketId().equals(marketId) && entity.tradeType() == tradeType) {
                return Optional.of(mapper.toDomain(entity));
            }
        }
        return Optional.empty();
    }

    @Override
    public void save(final Product product) {
        final ProductEntity entity = mapper.toEntity(product);
        transaction.writableState().products().put(entity.id(), entity);
    }
}
