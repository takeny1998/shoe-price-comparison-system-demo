package demo.collection.application.ports.output.repository;

import demo.collection.domain.entity.Collection;
import demo.common.domain.valueobject.CollectionId;
import java.util.Optional;

public interface CollectionRepository {
    Optional<Collection> findById(CollectionId id);

    void save(Collection collection);
}
