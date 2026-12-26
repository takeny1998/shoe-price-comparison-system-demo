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
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class CollectionApplicationServiceImpl implements CollectionApplicationService {
    private final ProductRepository products;
    private final CollectionRepository collections;
    private final CollectionDomainService domain;
    private final CollectionDataMapper mapper;
    private final ReplacementOutboxHelper outbox;
    private final Validator validator;

    @Override
    @Transactional
    public CollectionReceipt collect(final CollectionCommand command) {
        final Set<ConstraintViolation<CollectionCommand>> violations = validator.validate(command);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        final Optional<Collection> repeated = collections.findById(command.collectionId());
        if (repeated.isPresent()) {
            return mapper.toCollectionReceipt(repeated.get());
        }
        final Product product = products.findByMarket(command.marketId(), command.tradeType())
                .orElseGet(() -> {
                    final Product created = mapper.toProduct(command);
                    domain.createProduct(created);
                    return created;
                });
        final Collection created = domain.createCollection(product, mapper.toCollection(command, product.productId()))
                .collection();
        collections.save(created);
        products.save(product);
        return mapper.toCollectionReceipt(created);
    }

    @Override
    @Transactional
    public void updateItem(final UpdateItemCommand command) {
        final Collection collection = collections.findById(command.collectionId()).orElseThrow(
                () -> new CollectionNotFoundException("수집을 찾을 수 없습니다. ID=" + command.collectionId()));
        final Product product = products.findById(collection.productId()).orElseThrow(
                () -> new CollectionNotFoundException("수집의 상품을 찾을 수 없습니다. ID=" + collection.productId()));
        final CollectionItemUpdatedEvent event = domain.updateItem(product, collection, command.itemId());
        if (event == null) {
            return;
        }
        collections.save(event.collection());
        outbox.saveRequestOutboxMessage(mapper.toReplacementEventPayload(product, event), command.flowId(), event.createdAt());
    }

    @Override
    public Optional<CollectionFindResult> findCollection(final CollectionId id) {
        return collections.findById(id).map(mapper::toCollectionResult);
    }
}
