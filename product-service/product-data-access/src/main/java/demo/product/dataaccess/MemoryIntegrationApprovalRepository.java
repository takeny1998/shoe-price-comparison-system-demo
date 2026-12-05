package demo.product.dataaccess;

import demo.common.domain.IntegrationId;
import demo.product.application.ports.output.IntegrationApprovalRepository;
import demo.product.domain.entity.IntegrationApproval;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class MemoryIntegrationApprovalRepository implements IntegrationApprovalRepository {
    private final Map<IntegrationId, IntegrationApprovalSnapshot> snapshots = new HashMap<>();

    @Override
    public Optional<IntegrationApproval> findByIntegrationId(final IntegrationId id) {
        return Optional.ofNullable(snapshots.get(id)).map(IntegrationApprovalSnapshot::toDomain);
    }

    @Override
    public void save(final IntegrationApproval approval) {
        snapshots.put(approval.integrationId(), IntegrationApprovalSnapshot.from(approval));
    }
}
