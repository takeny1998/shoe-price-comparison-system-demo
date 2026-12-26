package demo.replacement.application.ports.output.repository;

import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.domain.entity.Replacement;
import java.util.Optional;
import java.util.UUID;

public interface ReplacementRepository {
    void saveCreated(Replacement replacement, UUID flowId);

    void save(Replacement replacement);

    Replacement getById(ReplacementId id);

    Optional<Replacement> findById(ReplacementId id);

    Optional<ReplacementId> findByFlowId(UUID flowId);
}
