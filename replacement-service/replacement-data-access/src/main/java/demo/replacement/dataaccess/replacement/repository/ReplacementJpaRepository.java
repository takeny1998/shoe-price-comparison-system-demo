package demo.replacement.dataaccess.replacement.repository;

import demo.replacement.dataaccess.replacement.entity.ReplacementEntity;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;


public interface ReplacementJpaRepository extends JpaRepository<ReplacementEntity, UUID> {

}
