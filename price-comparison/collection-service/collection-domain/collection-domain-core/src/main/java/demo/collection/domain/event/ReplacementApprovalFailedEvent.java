package demo.collection.domain.event;

import demo.collection.domain.entity.ReplacementApproval;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

@Builder
public record ReplacementApprovalFailedEvent(ReplacementApproval approval, Instant createdAt,
                                             List<String> failureMessages) implements ReplacementApprovalEvent {
    public ReplacementApprovalFailedEvent {
        failureMessages = List.copyOf(failureMessages);
    }
}
