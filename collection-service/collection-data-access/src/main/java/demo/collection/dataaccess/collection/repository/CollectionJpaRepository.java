package demo.collection.dataaccess.collection.repository;

import demo.collection.dataaccess.collection.entity.CollectionEntity;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;


public interface CollectionJpaRepository extends JpaRepository<CollectionEntity, UUID> {

}
