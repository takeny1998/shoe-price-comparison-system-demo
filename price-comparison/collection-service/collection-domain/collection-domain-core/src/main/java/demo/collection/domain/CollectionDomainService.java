package demo.collection.domain;

import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.entity.ReplacementApproval;
import demo.collection.domain.event.CollectionCreatedEvent;
import demo.collection.domain.event.CollectionEvent;
import demo.collection.domain.event.ReplacementApprovalEvent;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ReplacementId;

public interface CollectionDomainService {
    CollectionCreatedEvent createCollection(Product product, Collection collection);

    CollectionEvent updateItem(Product product, Collection collection, ItemId itemId);

    ReplacementApprovalEvent approveReplacement(Product product, Collection collection,
                                                ReplacementId replacementId, long revision);

    ReplacementApprovalEvent cancelReplacement(ReplacementApproval approval, CollectionId collectionId, long revision);
}
