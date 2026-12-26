package demo.collection.application.outbox.model.replacement;

import demo.common.domain.valueobject.ReplacementApprovalStatus;
import java.util.List;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ApprovalResponse(UUID replacementId, ReplacementApprovalStatus status, boolean cancellation,
                               List<String> failures) {
    public ApprovalResponse {
        failures = List.copyOf(failures);
    }
}
