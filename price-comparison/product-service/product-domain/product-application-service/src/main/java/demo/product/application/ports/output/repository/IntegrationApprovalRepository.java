package demo.product.application.ports.output.repository;

import demo.common.domain.valueobject.IntegrationId;
import demo.product.domain.entity.IntegrationApproval;
import java.util.Optional;

public interface IntegrationApprovalRepository {
    Optional<IntegrationApproval> findByIntegrationId(IntegrationId id);

    void save(IntegrationApproval approval);
}
