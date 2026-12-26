package demo.collection.dataaccess.adapter;

import demo.collection.application.ports.output.repository.ReplacementApprovalRepository;
import demo.collection.dataaccess.mapper.ReplacementApprovalDataAccessMapper;
import demo.collection.domain.entity.ReplacementApproval;
import demo.common.domain.valueobject.ReplacementId;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ReplacementApprovalRepositoryImpl implements ReplacementApprovalRepository {
    private final CollectionMemoryTransaction transaction;
    private final ReplacementApprovalDataAccessMapper mapper;

    @Override
    public Optional<ReplacementApproval> findById(final ReplacementId id) {
        return Optional.ofNullable(transaction.state().approvals().get(id)).map(mapper::toDomain);
    }

    @Override
    public void save(final ReplacementApproval approval) {
        transaction.writableState().approvals().put(approval.id(), mapper.toEntity(approval));
    }
}
