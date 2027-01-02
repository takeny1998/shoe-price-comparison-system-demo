package demo.replacement.dataaccess.replacement.adapter;

import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.application.ports.output.repository.ReplacementRepository;
import demo.replacement.dataaccess.replacement.entity.ReplacementFlowEntity;
import demo.replacement.dataaccess.replacement.mapper.ReplacementDataAccessMapper;
import demo.replacement.dataaccess.replacement.repository.ReplacementFlowJpaRepository;
import demo.replacement.dataaccess.replacement.repository.ReplacementJpaRepository;
import demo.replacement.domain.entity.Replacement;
import demo.replacement.domain.exception.ReplacementNotFoundException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@RequiredArgsConstructor
@Component
public final class ReplacementRepositoryImpl implements ReplacementRepository {
    private final ReplacementJpaRepository repository;

    private final ReplacementFlowJpaRepository flows;

    private final ReplacementDataAccessMapper mapper;

    @Override
    public void saveCreated(final Replacement replacement, final UUID flowId) {
        repository.save(mapper.toEntity(replacement));
        flows.save(new ReplacementFlowEntity(flowId, replacement.replacementId().value()));
    }

    @Override
    public void save(final Replacement replacement) {
        repository.save(mapper.toEntity(replacement));
    }

    @Override
    public Replacement getById(final ReplacementId id) {
        return findById(id)
                .orElseThrow(
                () -> new ReplacementNotFoundException("교체 회차를 찾을 수 없습니다. ID=" + id));
    }

    @Override
    public Optional<Replacement> findById(final ReplacementId id) {
        return repository
                .findById(id.value())
                .map(mapper::toDomain);
    }

    @Override
    public Optional<ReplacementId> findByFlowId(final UUID flowId) {
        return flows
                .findById(flowId)
                .map(entity -> new ReplacementId(entity.replacementId()));
    }
}
