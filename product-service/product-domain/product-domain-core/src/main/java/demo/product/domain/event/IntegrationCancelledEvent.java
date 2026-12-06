package demo.product.domain.event;

import demo.product.domain.entity.IntegrationApproval;
import java.time.Instant;

public final class IntegrationCancelledEvent extends IntegrationApprovalEvent {
    public IntegrationCancelledEvent(final IntegrationApproval approval, final Instant createdAt) {
        super(approval, createdAt);
    }
}
