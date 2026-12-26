package demo.replacement.application.ports.input.service;

import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.domain.valueobject.ReplacementStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReplacementApplicationService {
    Optional<ReplacementResult> findById(ReplacementId id);

    Optional<ReplacementId> findByFlowId(UUID flowId);

    record ReplacementResult(ReplacementId id, ReplacementStatus status, List<String> failures) {
        public ReplacementResult {
            failures = List.copyOf(failures);
        }
    }
}
