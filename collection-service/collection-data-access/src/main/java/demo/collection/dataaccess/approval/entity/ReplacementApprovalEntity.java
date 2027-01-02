package demo.collection.dataaccess.approval.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.ReplacementApprovalStatus;

@Entity
@Getter
@Accessors(fluent = true)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "replacement_approval")
public class ReplacementApprovalEntity {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "collection_id", nullable = false)
    private UUID collectionId;

    @Column(name = "revision", nullable = false)
    private long revision;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ReplacementApprovalStatus status;

    @Column(name = "created_at", nullable = false, secondPrecision = 9)
    private Instant createdAt;

    @Builder
    public ReplacementApprovalEntity(final UUID id,
            final UUID collectionId,
            final long revision,
            final ReplacementApprovalStatus status,
            final Instant createdAt) {
        this.id = id;
        this.collectionId = collectionId;
        this.revision = revision;
        this.status = status;
        this.createdAt = createdAt;
    }
}
