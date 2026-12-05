package demo.product.application.ports.output;

import demo.common.domain.IntegrationId;
import demo.product.domain.entity.IntegrationApproval;
import java.util.Optional;

public interface IntegrationApprovalRepository {
    Optional<IntegrationApproval> findByIntegrationId(IntegrationId id);

    void save(IntegrationApproval approval);
}
