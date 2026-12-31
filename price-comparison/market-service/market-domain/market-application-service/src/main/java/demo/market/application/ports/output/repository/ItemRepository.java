package demo.market.application.ports.output.repository;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.market.domain.entity.Item;
import java.util.List;
import java.util.Optional;

public interface ItemRepository {
    Optional<Money> findActivePrice(ProductId productId, ItemId itemId);

    void saveAll(List<Item> items);

    List<Item> findAllByProductId(ProductId productId);

    List<Item> findComparisonCandidates(List<ItemId> itemIds);
}
