package demo.collection.dataaccess.entity;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ReplacementApprovalStatus;
import demo.common.domain.valueobject.ReplacementId;
import java.time.Instant;
import lombok.Builder;

@Builder
public record ReplacementApprovalEntity(ReplacementId id, CollectionId collectionId, long revision,
                                        ReplacementApprovalStatus status, Instant createdAt) {}
