package demo.collection.application.ports.output.repository;

import demo.collection.domain.entity.ReplacementApproval;
import demo.common.domain.valueobject.ReplacementId;
import java.util.Optional;

public interface ReplacementApprovalRepository {
    Optional<ReplacementApproval> findById(ReplacementId id);

    void save(ReplacementApproval approval);
}
