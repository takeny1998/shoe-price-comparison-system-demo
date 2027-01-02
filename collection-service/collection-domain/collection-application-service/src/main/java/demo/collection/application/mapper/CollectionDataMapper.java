package demo.collection.application.mapper;

import demo.collection.application.outbox.model.replacement.ApprovalResponse;
import demo.collection.application.outbox.model.replacement.ProductReplacementEventPayload;
import demo.collection.application.ports.input.message.listener.CollectionMessageListener.ApprovalRequest;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionCommand;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionFindResult;
import demo.collection.application.ports.input.service.CollectionApplicationService.CollectionReceipt;
import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.event.CollectionItemUpdatedEvent;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.TradeType;

import org.springframework.stereotype.Component;

import java.util.List;

@Component
public final class CollectionDataMapper {
    public CollectionReceipt toCollectionReceipt(final Collection collection) {
        return CollectionReceipt.builder()
                .productId(collection.productId())
                .collectionId(collection.id())
                .build();
    }

    public Product toProduct(final ProductMarketId marketId, final TradeType tradeType) {
        return Product.builder()
                .marketId(marketId)
                .tradeType(tradeType)
                .build();
    }

    public Collection toCollection(final CollectionCommand command, final ProductId productId,
                                   final PriceValidityPeriod period) {
        return Collection.builder()
                .id(command.collectionId())
                .productId(productId)
                .price(new Money(command.price()))
                .period(period)
                .build();
    }

    public CollectionFindResult toCollectionResult(final Collection collection) {
        return CollectionFindResult.builder()
                .productId(collection.productId())
                .collectionId(collection.id())
                .price(collection.price())
                .collectedAt(collection.period().collectedAt())
                .validUntil(collection.period().validUntil())
                .revision(collection.revision())
                .itemId(collection.itemId())
                .build();
    }

    public ProductReplacementEventPayload toReplacementEventPayload(
            final Product product, final CollectionItemUpdatedEvent event) {
        final Collection collection = event.collection();
        return ProductReplacementEventPayload.builder()
                .productId(product.productId().value())
                .collectionId(collection.id().value())
                .itemId(event.itemId().value())
                .marketCode(product.marketId().marketCode())
                .tradeType(product.tradeType())
                .price(collection.price().amount())
                .revision(collection.revision())
                .collectedAt(collection.period().collectedAt())
                .validUntil(collection.period().validUntil())
                .build();
    }

    public ApprovalResponse toApprovalResponse(final ApprovalRequest request, final ReplacementApprovalStatus status,
                                               final boolean cancellation, final List<String> failures) {
        return ApprovalResponse.builder()
                .replacementId(request.replacementId().value())
                .status(status)
                .cancellation(cancellation)
                .failures(failures)
                .build();
    }
}
