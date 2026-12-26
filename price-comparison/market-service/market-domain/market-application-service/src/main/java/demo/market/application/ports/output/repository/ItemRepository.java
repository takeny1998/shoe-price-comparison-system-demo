package demo.market.application.ports.output.repository;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.market.domain.entity.Item;
import java.util.List;

public interface ItemRepository {
    void saveAll(List<Item> items);

    List<Item> findAllByProductId(ProductId productId);

    List<Item> findAllByItemIds(List<ItemId> itemIds);
}
