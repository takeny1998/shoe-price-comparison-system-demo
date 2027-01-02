package demo.replacement.dataaccess.replacement.repository;

import demo.replacement.dataaccess.replacement.entity.ReplacementFlowEntity;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;


public interface ReplacementFlowJpaRepository extends JpaRepository<ReplacementFlowEntity, UUID> {

}
