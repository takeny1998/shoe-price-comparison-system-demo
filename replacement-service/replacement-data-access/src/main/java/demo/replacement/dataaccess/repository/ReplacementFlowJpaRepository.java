package demo.replacement.dataaccess.repository;

import demo.replacement.dataaccess.entity.ReplacementFlowEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;


public interface ReplacementFlowJpaRepository extends JpaRepository<ReplacementFlowEntity, UUID> {

}
