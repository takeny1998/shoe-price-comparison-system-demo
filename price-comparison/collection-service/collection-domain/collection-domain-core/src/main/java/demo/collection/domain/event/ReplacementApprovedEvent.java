package demo.collection.domain.event;

import demo.collection.domain.entity.ReplacementApproval;
import java.time.Instant;
import lombok.Builder;

@Builder
public record ReplacementApprovedEvent(ReplacementApproval approval, Instant createdAt) implements ReplacementApprovalEvent {}
