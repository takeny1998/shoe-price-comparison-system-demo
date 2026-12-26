package demo.integration.application.ports.output.repository;

import demo.common.domain.valueobject.ReplacementId;
import demo.integration.domain.entity.Integration;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationRepository {
    void saveCreated(Integration integration, UUID flowId);

    void save(Integration integration);

    Optional<Integration> findById(ReplacementId id);

    Optional<ReplacementId> findByFlowId(UUID flowId);
}
