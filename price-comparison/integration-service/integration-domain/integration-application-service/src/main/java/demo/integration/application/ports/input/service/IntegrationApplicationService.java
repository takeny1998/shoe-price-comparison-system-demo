package demo.integration.application.ports.input.service;

import demo.common.domain.valueobject.ReplacementId;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationApplicationService {
    Optional<IntegrationResult> findById(ReplacementId id);

    Optional<ReplacementId> findByFlowId(UUID flowId);

    record IntegrationResult(ReplacementId id, IntegrationStatus status, List<String> failures) {
        public IntegrationResult {
            failures = List.copyOf(failures);
        }
    }
}
