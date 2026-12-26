package demo.product.domain.event;

import lombok.Builder;
import demo.product.domain.entity.IntegrationApproval;
import java.time.Instant;

public final class IntegrationCancelledEvent extends IntegrationApprovalEvent {
    @Builder
    public IntegrationCancelledEvent(final IntegrationApproval approval, final Instant createdAt) {
        super(approval, createdAt);
    }
}
