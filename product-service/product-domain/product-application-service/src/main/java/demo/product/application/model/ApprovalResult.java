package demo.product.application.model;

import java.util.List;
import java.util.UUID;

public record ApprovalResult(UUID acceptanceId, UUID sagaId, UUID integrationId, String status, List<String> reasons) {
    public ApprovalResult {
        reasons = List.copyOf(reasons);
    }
}
