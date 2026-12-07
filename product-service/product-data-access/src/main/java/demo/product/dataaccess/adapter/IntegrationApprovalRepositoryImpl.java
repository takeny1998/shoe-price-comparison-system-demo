package demo.product.dataaccess.adapter;

import demo.common.domain.valueobject.IntegrationId;
import demo.product.application.ports.output.repository.IntegrationApprovalRepository;
import demo.product.dataaccess.mapper.IntegrationApprovalDataAccessMapper;
import demo.product.domain.entity.IntegrationApproval;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class IntegrationApprovalRepositoryImpl implements IntegrationApprovalRepository {
    private final ProductMemoryTransaction transaction;
    private final IntegrationApprovalDataAccessMapper mapper = new IntegrationApprovalDataAccessMapper();

    @Override
    public Optional<IntegrationApproval> findByIntegrationId(final IntegrationId id) {
        synchronized (transaction) {
            return Optional.ofNullable(transaction.state().approvals().get(id)).map(mapper::toDomain);
        }
    }

    @Override
    public void save(final IntegrationApproval approval) {
        synchronized (transaction) {
            transaction.state().approvals().put(approval.integrationId(), mapper.toSnapshot(approval));
        }
    }
}
