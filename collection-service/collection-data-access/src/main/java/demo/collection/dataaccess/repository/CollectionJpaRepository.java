package demo.collection.dataaccess.repository;

import demo.collection.dataaccess.entity.CollectionEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;


public interface CollectionJpaRepository extends JpaRepository<CollectionEntity, UUID> {

}
