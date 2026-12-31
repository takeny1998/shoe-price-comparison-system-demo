package demo.collection.domain.event;

import demo.collection.domain.entity.ReplacementApproval;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

@Builder
public record ReplacementApprovalFailedEvent(
        ReplacementApproval approval,

        Instant createdAt,

        List<String> failureMessages) implements ReplacementApprovalEvent {
    public ReplacementApprovalFailedEvent {
        failureMessages = List.copyOf(failureMessages);
    }
}
