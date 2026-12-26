package demo.market.dataaccess.adapter;

import demo.market.application.ports.output.repository.ItemRepository;
import demo.market.dataaccess.repository.ItemJpaRepository;
import demo.market.dataaccess.mapper.ItemDataAccessMapper;
import demo.market.domain.entity.Item;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ItemId;
import java.util.List;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ItemRepositoryImpl implements ItemRepository {
    private final ItemJpaRepository repository;
    private final ItemDataAccessMapper mapper;
    @Override
    public List<Item> findAllByProductId(final ProductId productId) {
        return repository.findAllByProductId(productId.value()).stream().map(mapper::toDomain).toList();
    }

    @Override
    public List<Item> findAllByItemIds(final List<ItemId> itemIds) {
        return repository.findAllByItemIdIn(itemIds.stream().map(ItemId::value).toList())
                .stream().map(mapper::toDomain).toList();
    }

    @Override
    public void saveAll(final List<Item> items) {
        repository.saveAll(items.stream().map(mapper::toEntity).toList());
    }
}
