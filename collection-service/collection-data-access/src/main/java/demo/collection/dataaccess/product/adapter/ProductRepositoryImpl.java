package demo.collection.dataaccess.product.adapter;

import demo.collection.application.ports.output.repository.ProductRepository;
import demo.collection.dataaccess.product.mapper.ProductDataAccessMapper;
import demo.collection.dataaccess.product.repository.ProductJpaRepository;
import demo.collection.domain.entity.Product;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.Optional;

@RequiredArgsConstructor
@Component
public final class ProductRepositoryImpl implements ProductRepository {
    private final ProductJpaRepository repository;

    private final ProductDataAccessMapper mapper;

    @Override
    public Optional<Product> findById(final ProductId id) {
        return repository
                .findById(id.value())
                .map(mapper::toDomain);
    }

    @Override
    public Optional<Product> findByMarket(final ProductMarketId marketId, final TradeType tradeType) {
        return repository.findByMarketCodeAndMarketProductCodeAndTradeType(
                marketId.marketCode(), marketId.marketProductCode(), tradeType)
                        .map(mapper::toDomain);
    }

    @Override
    public void save(final Product product) {
        repository.save(mapper.toEntity(product));
    }
}
