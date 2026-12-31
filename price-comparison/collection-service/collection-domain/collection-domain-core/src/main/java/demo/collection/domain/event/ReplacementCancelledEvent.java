package demo.collection.domain.event;

import demo.collection.domain.entity.ReplacementApproval;

import lombok.Builder;

import java.time.Instant;

@Builder
public record ReplacementCancelledEvent(ReplacementApproval approval, Instant createdAt)
        implements ReplacementApprovalEvent {}
