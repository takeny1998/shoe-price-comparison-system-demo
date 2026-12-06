package demo.product.domain.event;

import demo.product.domain.entity.IntegrationApproval;
import java.time.Instant;

public final class IntegrationAcceptedEvent extends IntegrationApprovalEvent {
    public IntegrationAcceptedEvent(final IntegrationApproval approval, final Instant createdAt) {
        super(approval, createdAt);
    }
}
