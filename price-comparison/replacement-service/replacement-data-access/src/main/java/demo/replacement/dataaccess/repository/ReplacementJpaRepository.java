package demo.replacement.dataaccess.repository;

import demo.replacement.dataaccess.entity.ReplacementEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;


public interface ReplacementJpaRepository extends JpaRepository<ReplacementEntity, UUID> {

}
