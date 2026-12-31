package demo.collection.domain.entity;

import demo.common.domain.entity.BaseEntity;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;

import lombok.Builder;
import lombok.Getter;
import lombok.experimental.Accessors;

import java.time.Instant;

@Accessors(fluent = true)
public final class ReplacementApproval extends BaseEntity<ReplacementId> {
    @Getter
    private final CollectionId collectionId;

    @Getter
    private final long revision;

    @Getter
    private ReplacementApprovalStatus status;

    @Getter
    private final Instant createdAt;

    @Builder
    public ReplacementApproval(final ReplacementId id, final CollectionId collectionId, final long revision,
                               final ReplacementApprovalStatus status, final Instant createdAt) {
        super(id);
        this.collectionId = collectionId;
        this.revision = revision;
        this.status = status;
        this.createdAt = createdAt;
    }

    public void updateStatus(final ReplacementApprovalStatus next) {
        status = next;
    }
}
