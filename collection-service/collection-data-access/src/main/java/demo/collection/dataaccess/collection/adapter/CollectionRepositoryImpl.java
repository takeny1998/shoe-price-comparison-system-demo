package demo.collection.dataaccess.collection.adapter;

import demo.collection.application.ports.output.repository.CollectionRepository;
import demo.collection.dataaccess.collection.mapper.CollectionDataAccessMapper;
import demo.collection.dataaccess.collection.repository.CollectionJpaRepository;
import demo.collection.domain.entity.Collection;
import demo.common.domain.valueobject.CollectionId;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Component;

import java.util.Optional;

@RequiredArgsConstructor
@Component
public final class CollectionRepositoryImpl implements CollectionRepository {
    private final CollectionJpaRepository repository;

    private final CollectionDataAccessMapper mapper;

    @Override
    public Optional<Collection> findById(final CollectionId id) {
        return repository
                .findById(id.value())
                .map(mapper::toDomain);
    }

    @Override
    public void save(final Collection value) {
        repository.save(mapper.toEntity(value));
    }
}
