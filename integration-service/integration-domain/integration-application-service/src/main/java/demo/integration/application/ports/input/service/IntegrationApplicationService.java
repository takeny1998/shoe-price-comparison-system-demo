package demo.integration.application.ports.input.service;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationApplicationService {
    Optional<IntegrationResult> findById(IntegrationId id);

    Optional<IntegrationId> findByFlowId(UUID flowId);

    record IntegrationResult(IntegrationId id, IntegrationStatus status, List<String> failures) {
        public IntegrationResult {
            failures = List.copyOf(failures);
        }
    }
}
