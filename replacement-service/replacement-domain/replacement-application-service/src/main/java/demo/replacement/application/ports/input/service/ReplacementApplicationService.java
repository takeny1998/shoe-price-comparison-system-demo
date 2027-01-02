package demo.replacement.application.ports.input.service;

import demo.common.application.validation.RequiredId;
import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.domain.valueobject.ReplacementStatus;

import jakarta.validation.constraints.NotNull;

import lombok.Builder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReplacementApplicationService {
    Optional<ReplacementResult> findById(@RequiredId ReplacementId id);

    Optional<ReplacementId> findByFlowId(@NotNull UUID flowId);

    @Builder
    record ReplacementResult(ReplacementId id, ReplacementStatus status, List<String> failures) {
        public ReplacementResult {
            failures = List.copyOf(failures);
        }
    }
}
