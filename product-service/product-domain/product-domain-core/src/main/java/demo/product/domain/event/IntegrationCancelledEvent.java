package demo.product.domain.event;

import demo.product.domain.entity.IntegrationApproval;
import java.time.Instant;

public record IntegrationCancelledEvent(IntegrationApproval approval, Instant createdAt)
        implements IntegrationApprovalEvent {
}
