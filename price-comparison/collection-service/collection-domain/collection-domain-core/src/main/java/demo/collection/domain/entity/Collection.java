package demo.collection.domain.entity;

import demo.common.domain.entity.AggregateRoot;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;
import demo.collection.domain.exception.CollectionDomainException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;
import org.jspecify.annotations.Nullable;

@Accessors(fluent = true)
public final class Collection extends AggregateRoot<CollectionId> {
    @Getter
    private final ProductId productId;
    @Getter
    private final Money price;
    @Getter
    private final Instant collectedAt;
    @Getter
    private final Instant validUntil;
    private @Nullable Instant createdAt;
    @Getter
    private @Nullable ItemId itemId;
    @Getter
    private long revision;

    @Builder
    public Collection(final CollectionId id, final ProductId productId, final Money price,
                      final Instant collectedAt, final Instant validUntil, final @Nullable Instant createdAt,
                      final @Nullable ItemId itemId, final long revision) {
        super(id);
        this.productId = productId;
        this.price = price;
        this.collectedAt = collectedAt;
        this.validUntil = validUntil;
        this.createdAt = createdAt;
        this.itemId = itemId;
        this.revision = revision;
    }

    public List<String> validate() {
        final List<String> failures = new ArrayList<>();
        if (createdAt != null) {
            failures.add("이미 초기화된 수집입니다.");
        }
        if (itemId != null) {
            failures.add("초기화 전에는 식별 결과가 없어야 합니다.");
        }
        if (revision != 0) {
            failures.add("초기화 전 식별 순서는 0이어야 합니다.");
        }
        return failures;
    }

    public void initialize(final Instant time) {
        createdAt = time;
    }

    public Instant createdAt() {
        final Instant time = createdAt;
        if (time == null) {
            throw new CollectionDomainException("초기화된 수집의 생성 시각이 필요합니다.");
        }
        return time;
    }

    public void requireSameObservation(final Money requestedPrice, final Instant requestedAt, final Instant requestedUntil) {
        if (!price.equals(requestedPrice) || !collectedAt.equals(requestedAt) || !validUntil.equals(requestedUntil)) {
            throw new CollectionDomainException("가격이나 수집·만료 시각을 정정하려면 새 수집 ID가 필요합니다.");
        }
    }

    public void updateItem(final ItemId next) {
        itemId = next;
        revision++;
    }

    public ReplacementApproval constructApproval(final ReplacementId replacementId, final long requestedRevision,
                                                final ReplacementApprovalStatus status, final Instant time) {
        return ReplacementApproval.builder()
                .id(replacementId)
                .collectionId(id())
                .revision(requestedRevision)
                .status(status)
                .createdAt(time)
                .build();
    }
}
