package demo.collection.application;

import demo.collection.application.mapper.CollectionDataMapper;
import demo.collection.application.outbox.scheduler.replacement.ReplacementOutboxHelper;
import demo.collection.application.ports.input.service.CollectionApplicationService;
import demo.collection.application.ports.output.repository.CollectionRepository;
import demo.collection.application.ports.output.repository.ProductRepository;
import demo.collection.domain.CollectionDomainService;
import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.event.CollectionItemUpdatedEvent;
import demo.collection.domain.exception.CollectionNotFoundException;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductMarketId;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;

import java.util.Optional;

@Validated
@RequiredArgsConstructor
@Service
public class CollectionApplicationServiceImpl implements CollectionApplicationService {
    private final ProductRepository products;

    private final CollectionRepository collections;

    private final CollectionDomainService domain;

    private final CollectionDataMapper mapper;

    private final ReplacementOutboxHelper outbox;

    @Override
    @Transactional
    public CollectionReceipt collect(final CollectionCommand command) {
        final PriceValidityPeriod period = new PriceValidityPeriod(command.collectedAt(), command.validUntil());
        final ProductMarketId marketId = new ProductMarketId(command.marketCode(), command.marketProductCode());
        final Optional<Collection> repeated = collections.findById(command.collectionId());
        if (repeated.isPresent()) {
            final Collection original = repeated.get();
            original.requireSameObservation(new Money(command.price()), period);
            productOf(original).requireSameMarket(marketId, command.tradeType());
            return mapper.toCollectionReceipt(original);
        }

        final Product product = products.findByMarket(marketId, command.tradeType())
                .orElseGet(() -> {
                    final Product created = mapper.toProduct(marketId, command.tradeType());
                    created.initialize();
                    return created;
                });
        final Collection created =
                domain.createCollection(product, mapper.toCollection(command, product.productId(), period))
                .collection();
        collections.save(created);
        products.save(product);
        return mapper.toCollectionReceipt(created);
    }

    @Override
    @Transactional
    public void updateItem(final UpdateItemCommand command) {
        final Collection collection = collections
                .findById(command.collectionId())
                .orElseThrow(
                () -> new CollectionNotFoundException("수집을 찾을 수 없습니다. ID=" + command.collectionId()));
        final Product product = productOf(collection);
        if (domain.updateItem(product, collection, command.itemId()) instanceof CollectionItemUpdatedEvent event) {
            collections.save(event.collection());
            outbox.saveRequestOutboxMessage(mapper.toReplacementEventPayload(product, event),
                    command.flowId(), event.createdAt());
        }
    }

    private Product productOf(final Collection collection) {
        return products
                .findById(collection.productId())
                .orElseThrow(
                () -> new CollectionNotFoundException("수집의 상품을 찾을 수 없습니다. ID=" + collection.productId()));
    }

    @Override
    public Optional<CollectionFindResult> findCollection(final CollectionId id) {
        return collections
                .findById(id)
                .map(mapper::toCollectionResult);
    }
}
