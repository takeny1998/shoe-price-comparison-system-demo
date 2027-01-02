package demo.collection.dataaccess.approval.repository;

import demo.collection.dataaccess.approval.entity.ReplacementApprovalEntity;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;


public interface ReplacementApprovalJpaRepository extends JpaRepository<ReplacementApprovalEntity, UUID> {

}
