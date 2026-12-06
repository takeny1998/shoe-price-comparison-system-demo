package demo.product.dataaccess;

import demo.common.domain.valueobject.IntegrationId;
import demo.product.application.ports.output.repository.IntegrationApprovalRepository;
import demo.product.domain.entity.IntegrationApproval;
import java.util.Optional;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationApprovalRepositoryImpl implements IntegrationApprovalRepository {
    private final ProductMemoryTransaction transaction;

    @Override
    public Optional<IntegrationApproval> findByIntegrationId(final IntegrationId id) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state.approvals().get(id)).map(IntegrationApprovalSnapshot::toDomain);
        }
    }

    @Override
    public void save(final IntegrationApproval approval) {
        synchronized (transaction) {
            transaction.state.approvals().put(approval.integrationId(), IntegrationApprovalSnapshot.from(approval));
        }
    }
}
