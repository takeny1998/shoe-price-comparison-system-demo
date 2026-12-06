package demo.product.domain.event;

import demo.product.domain.entity.IntegrationApproval;
import java.time.Instant;
import java.util.List;

public final class IntegrationFailedEvent extends IntegrationApprovalEvent {
    public IntegrationFailedEvent(final IntegrationApproval approval, final Instant createdAt, final List<String> failureMessages) {
        super(approval, createdAt, failureMessages);
    }
}
