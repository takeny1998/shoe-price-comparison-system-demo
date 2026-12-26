package demo.market.dataaccess.adapter;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.market.application.ports.output.repository.ItemRepository;
import demo.market.dataaccess.entity.ItemEntity;
import demo.market.dataaccess.mapper.ItemDataAccessMapper;
import demo.market.domain.entity.Item;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ItemRepositoryImpl implements ItemRepository {
    private final MarketMemoryTransaction transaction;
    private final ItemDataAccessMapper mapper;

    @Override
    public List<Item> findAllByProductId(final ProductId productId) {
        return transaction.state().items().values().stream().filter(entity -> entity.productId().equals(productId))
                .map(mapper::toDomain).toList();
    }

    @Override
    public List<Item> findAllByItemIds(final List<ItemId> itemIds) {
        return transaction.state().items().values().stream().filter(entity -> itemIds.contains(entity.itemId()))
                .map(mapper::toDomain).toList();
    }

    @Override
    public void saveAll(final List<Item> items) {
        for (final Item item : items) {
            final ItemEntity entity = mapper.toEntity(item);
            transaction.writableState().items().put(entity.id(), entity);
        }
    }
}
