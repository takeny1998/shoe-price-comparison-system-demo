package demo.collection.application.mapper;

import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ReplacementOutboxMessage.ProductReplacementEventPayload;
import demo.collection.application.ports.input.message.listener.CollectionMessageListener.ApprovalRequest;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionFindResult;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionReceipt;
import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.event.CollectionItemUpdatedEvent;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import java.util.List;

public final class CollectionDataMapper {
    public CollectionReceipt toCollectionReceipt(final Collection collection) {
        return CollectionReceipt.builder()
                .productId(collection.productId())
                .collectionId(collection.id())
                .build();
    }

    public Product toProduct(final CollectionCommand command) {
        return Product.builder()
                .marketId(command.marketId())
                .tradeType(command.tradeType())
                .build();
    }

    public Collection toCollection(final CollectionCommand command, final ProductId productId) {
        return Collection.builder()
                .id(command.collectionId())
                .productId(productId)
                .price(command.price())
                .collectedAt(command.collectedAt())
                .validUntil(command.validUntil())
                .build();
    }

    public CollectionFindResult toCollectionResult(final Collection collection) {
        return CollectionFindResult.builder()
                .productId(collection.productId())
                .collectionId(collection.id())
                .price(collection.price())
                .collectedAt(collection.collectedAt())
                .validUntil(collection.validUntil())
                .revision(collection.revision())
                .itemId(collection.itemId())
                .build();
    }

    public ProductReplacementEventPayload toReplacementEventPayload(final Product product, final CollectionItemUpdatedEvent event) {
        final Collection collection = event.collection();
        return ProductReplacementEventPayload.builder()
                .productId(product.productId().value())
                .collectionId(collection.id().value())
                .itemId(event.itemId().value())
                .marketCode(product.marketId().marketCode())
                .tradeType(product.tradeType())
                .price(collection.price().amount())
                .revision(collection.revision())
                .collectedAt(collection.collectedAt())
                .validUntil(collection.validUntil())
                .build();
    }

    public ApprovalResponse toApprovalResponse(final ApprovalRequest request, final ReplacementApprovalStatus status,
                                               final boolean cancellation, final List<String> failures) {
        return ApprovalResponse.builder()
                .flowId(request.flowId())
                .sagaId(request.sagaId())
                .replacementId(request.replacementId())
                .status(status)
                .cancellation(cancellation)
                .failures(failures)
                .build();
    }
}
