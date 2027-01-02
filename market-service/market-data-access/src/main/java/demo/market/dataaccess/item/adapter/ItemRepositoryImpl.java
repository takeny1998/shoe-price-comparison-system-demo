package demo.market.dataaccess.item.adapter;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.market.application.ports.output.repository.ItemRepository;
import demo.market.dataaccess.item.entity.ItemEntity;
import demo.market.dataaccess.item.mapper.ItemDataAccessMapper;
import demo.market.dataaccess.item.repository.ItemJpaRepository;
import demo.market.domain.entity.Item;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class ItemRepositoryImpl implements ItemRepository {
    private final ItemJpaRepository repository;

    private final ItemDataAccessMapper mapper;

    @Override
    public Optional<Money> findActivePrice(final ProductId productId, final ItemId itemId) {
        return repository
                .findActivePrice(productId.value(), itemId.value())
                .map(Money::new);
    }

    @Override
    public List<Item> findAllByProductId(final ProductId productId) {
        return repository
                .findAllByProductId(productId.value())
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<Item> findComparisonCandidates(final List<ItemId> itemIds) {
        final List<UUID> ids = itemIds
                .stream()
                .map(ItemId::value)
                .toList();

        return repository
                .findComparisonCandidates(ids)
                .stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public void saveAll(final List<Item> items) {
        final List<ItemEntity> entities = items
                .stream()
                .map(mapper::toEntity)
                .toList();

        repository.saveAll(entities);
    }
}
