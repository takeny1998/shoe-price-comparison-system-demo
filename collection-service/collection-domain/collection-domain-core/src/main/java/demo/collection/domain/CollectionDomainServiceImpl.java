package demo.collection.domain;

import demo.collection.domain.entity.Collection;
import demo.collection.domain.entity.Product;
import demo.collection.domain.entity.ReplacementApproval;
import demo.collection.domain.event.CollectionCreatedEvent;
import demo.collection.domain.event.CollectionEvent;
import demo.collection.domain.event.CollectionItemUnchangedEvent;
import demo.collection.domain.event.CollectionItemUpdatedEvent;
import demo.collection.domain.event.ReplacementApprovalEvent;
import demo.collection.domain.event.ReplacementApprovalFailedEvent;
import demo.collection.domain.event.ReplacementApprovedEvent;
import demo.collection.domain.event.ReplacementCancelledEvent;
import demo.collection.domain.exception.CollectionDomainException;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;

import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public final class CollectionDomainServiceImpl implements CollectionDomainService {
    private final Clock clock;

    @Override
    public CollectionCreatedEvent createCollection(final Product product, final Collection collection) {
        validateProduct(product, collection);
        validateFreshness(product, collection);
        final List<String> failures = collection.validate();
        if (!failures.isEmpty()) {
            throw new CollectionDomainException(String.join(", ", failures));
        }

        final Instant createdAt = clock.instant();
        collection.initialize(createdAt);
        product.updateCollection(collection.id(), collection.period().collectedAt());
        return CollectionCreatedEvent.builder()
                .collection(collection)
                .createdAt(createdAt)
                .build();
    }

    @Override
    public CollectionEvent updateItem(final Product product, final Collection collection,
                                      final ItemId itemId) {
        if (!collection.id().equals(product.collectionId())) {
            throw new CollectionDomainException("현재 수집만 식별할 수 있습니다.");
        }

        if (itemId.equals(collection.itemId())) {
            return CollectionItemUnchangedEvent.builder().collection(collection).createdAt(clock.instant()).build();
        }

        collection.updateItem(itemId);
        return CollectionItemUpdatedEvent.builder()
                .collection(collection)
                .itemId(itemId)
                .createdAt(clock.instant())
                .build();
    }

    @Override
    public ReplacementApprovalEvent approveReplacement(final Product product, final Collection collection,
                                                       final ReplacementId replacementId, final long revision) {
        final List<String> failures = new ArrayList<>();
        validateCurrentCollection(product, collection, failures);
        validateRevision(collection, revision, failures);
        final Instant createdAt = clock.instant();
        if (!failures.isEmpty()) {
            return ReplacementApprovalFailedEvent.builder()
                    .approval(
                            collection.constructApproval(
                                    replacementId,
                                    revision,
                                    ReplacementApprovalStatus.FAILED,
                                    createdAt))
                    .createdAt(createdAt)
                    .failureMessages(failures)
                    .build();
        }

        return ReplacementApprovedEvent.builder()
                .approval(
                        collection.constructApproval(
                                replacementId,
                                revision,
                                ReplacementApprovalStatus.APPROVED,
                                createdAt))
                .createdAt(createdAt)
                .build();
    }

    @Override
    public ReplacementApprovalEvent cancelReplacement(final ReplacementApproval approval,
                                                        final CollectionId collectionId, final long revision) {
        if (!approval.collectionId().equals(collectionId) || approval.revision() != revision) {
            throw new CollectionDomainException("취소 요청의 수집 또는 식별 순서가 원래 승인과 다릅니다.");
        }

        final Instant createdAt = clock.instant();
        if (approval.status() != ReplacementApprovalStatus.APPROVED) {
            approval.updateStatus(ReplacementApprovalStatus.FAILED);
            return ReplacementApprovalFailedEvent.builder()
                    .approval(approval)
                    .createdAt(createdAt)
                    .failureMessages(List.of("승인된 교체만 취소할 수 있습니다."))
                    .build();
        }

        approval.updateStatus(ReplacementApprovalStatus.CANCELLED);
        return ReplacementCancelledEvent.builder()
                .approval(approval)
                .createdAt(createdAt)
                .build();
    }

    private void validateProduct(final Product product, final Collection collection) {
        if (!product.productId().equals(collection.productId())) {
            throw new CollectionDomainException("수집이 해당 상품에 속하지 않습니다.");
        }
    }

    private void validateFreshness(final Product product, final Collection collection) {
        final Instant previous = product.collectedAt();
        if (previous != null && !collection.period().collectedAt().isAfter(previous)) {
            throw new CollectionDomainException("현재 수집보다 최신 수집만 수용할 수 있습니다.");
        }
    }

    private void validateCurrentCollection(
            final Product product, final Collection collection, final List<String> failures) {
        if (!collection.id().equals(product.collectionId())) {
            failures.add("요청한 수집보다 새로운 결과가 있습니다.");
        }
    }

    private void validateRevision(final Collection collection, final long revision, final List<String> failures) {
        if (collection.revision() != revision) {
            failures.add("수집 식별 순서가 일치하지 않습니다.");
        }
    }
}
