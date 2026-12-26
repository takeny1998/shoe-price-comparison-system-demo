package demo.replacement.dataaccess.adapter;

import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.dataaccess.entity.ReplacementEntity;
import demo.replacement.dataaccess.mapper.ReplacementDataAccessMapper;
import demo.replacement.domain.entity.Replacement;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class ReplacementRepositoryImpl implements ReplacementRepository {
    private final ReplacementMemoryTransaction transaction;
    private final ReplacementDataAccessMapper mapper;

    @Override
    public void saveCreated(final Replacement replacement, final UUID flowId) {
        final ReplacementMemoryTransaction.State state = transaction.writableState();
        final ReplacementEntity entity = mapper.toEntity(replacement);
        state.replacements().put(entity.id(), entity);
        state.flowIds().put(flowId, entity.id());
    }

    @Override
    public void save(final Replacement replacement) {
        final ReplacementEntity entity = mapper.toEntity(replacement);
        transaction.writableState().replacements().put(entity.id(), entity);
    }

    @Override
    public Optional<Replacement> findById(final ReplacementId id) {
        return Optional.ofNullable(transaction.state().replacements().get(id)).map(mapper::toDomain);
    }

    @Override
    public Optional<ReplacementId> findByFlowId(final UUID flowId) {
        return Optional.ofNullable(transaction.state().flowIds().get(flowId));
    }
}
