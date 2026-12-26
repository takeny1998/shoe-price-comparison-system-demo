package demo.collection.dataaccess.repository;

import demo.collection.dataaccess.entity.ReplacementApprovalEntity;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;


public interface ReplacementApprovalJpaRepository extends JpaRepository<ReplacementApprovalEntity, UUID> {

}
