package demo.collection.dataaccess.adapter;

import demo.collection.application.ports.output.repository.CollectionRepository;
import demo.collection.dataaccess.mapper.CollectionDataAccessMapper;
import demo.collection.domain.entity.Collection;
import demo.common.domain.valueobject.CollectionId;
import java.util.Optional;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class CollectionRepositoryImpl implements CollectionRepository {
    private final CollectionMemoryTransaction transaction;
    private final CollectionDataAccessMapper mapper;

    @Override
    public Optional<Collection> findById(final CollectionId id) {
        return Optional.ofNullable(transaction.state().collections().get(id)).map(mapper::toDomain);
    }

    @Override
    public void save(final Collection collection) {
        transaction.writableState().collections().put(collection.id(), mapper.toEntity(collection));
    }
}
