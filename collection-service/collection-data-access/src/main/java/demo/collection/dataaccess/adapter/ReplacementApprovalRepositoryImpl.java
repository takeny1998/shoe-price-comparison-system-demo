package demo.collection.dataaccess.adapter;

import demo.collection.application.ports.output.repository.ReplacementApprovalRepository;
import demo.collection.dataaccess.mapper.ReplacementApprovalDataAccessMapper;
import demo.collection.dataaccess.repository.ReplacementApprovalJpaRepository;
import demo.collection.domain.entity.ReplacementApproval;
import demo.common.domain.valueobject.ReplacementId;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.Optional;

@RequiredArgsConstructor
@Component
public final class ReplacementApprovalRepositoryImpl implements ReplacementApprovalRepository {
    private final ReplacementApprovalJpaRepository repository;

    private final ReplacementApprovalDataAccessMapper mapper;

    @Override
    public Optional<ReplacementApproval> findById(final ReplacementId id) {
        return repository
                .findById(id.value())
                .map(mapper::toDomain);
    }

    @Override
    public void save(final ReplacementApproval value) {
        repository.save(mapper.toEntity(value));
    }
}
