package demo.product.domain.event;

import demo.common.domain.event.DomainEvent;
import demo.product.domain.entity.IntegrationApproval;
import java.time.Instant;
import java.util.List;

public abstract class IntegrationApprovalEvent extends DomainEvent<IntegrationApproval> {
    protected IntegrationApprovalEvent(final IntegrationApproval approval, final Instant createdAt) {
        super(approval, createdAt);
    }

    protected IntegrationApprovalEvent(final IntegrationApproval approval, final Instant createdAt, final List<String> failureMessages) {
        super(approval, createdAt, failureMessages);
    }

    public IntegrationApproval approval() {
        return aggregateRoot();
    }
}
