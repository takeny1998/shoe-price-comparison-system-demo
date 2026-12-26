package demo.collection.domain;

import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.entity.ReplacementApproval;
import demo.collection.domain.event.CollectionCreatedEvent;
import demo.collection.domain.event.CollectionItemUpdatedEvent;
import demo.collection.domain.event.ReplacementApprovalEvent;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ReplacementId;
import org.jspecify.annotations.Nullable;

public interface CollectionDomainService {
    void createProduct(Product product);

    CollectionCreatedEvent createCollection(Product product, Collection collection);

    @Nullable CollectionItemUpdatedEvent updateItem(Product product, Collection collection, ItemId itemId);

    ReplacementApprovalEvent approveReplacement(Product product, Collection collection,
                                                ReplacementId replacementId, long revision);

    ReplacementApprovalEvent cancelReplacement(ReplacementApproval approval);
}
