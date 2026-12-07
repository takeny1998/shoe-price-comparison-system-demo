package demo.product.domain.event;

import lombok.Builder;
import demo.product.domain.entity.IntegrationApproval;
import java.time.Instant;
import java.util.List;

public final class IntegrationFailedEvent extends IntegrationApprovalEvent {
    @Builder
    public IntegrationFailedEvent(final IntegrationApproval approval, final Instant createdAt, final List<String> failureMessages) {
        super(approval, createdAt, failureMessages);
    }
}
