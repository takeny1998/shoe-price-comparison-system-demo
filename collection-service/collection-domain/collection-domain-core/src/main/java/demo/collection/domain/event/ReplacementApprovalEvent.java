package demo.collection.domain.event;

import demo.collection.domain.entity.ReplacementApproval;
import java.time.Instant;
import java.util.List;

public sealed interface ReplacementApprovalEvent permits ReplacementApprovedEvent,
        ReplacementCancelledEvent, ReplacementApprovalFailedEvent {
    ReplacementApproval approval();

    Instant createdAt();

    default List<String> failureMessages() {
        return List.of();
    }
}
