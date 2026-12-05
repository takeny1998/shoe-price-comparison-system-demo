package demo.integration.application.ports.output;

import demo.common.domain.IntegrationId;
import demo.integration.domain.entity.Integration;
import java.util.Optional;
import java.util.UUID;

public interface IntegrationRepository {
    Optional<Integration> findById(IntegrationId id);

    Optional<IntegrationId> findByFlowId(UUID flowId);
}
