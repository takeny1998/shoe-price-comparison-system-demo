package demo.product.domain.event;

import demo.product.domain.entity.IntegrationApproval;
import java.time.Instant;
import java.util.List;

public record IntegrationFailedEvent(IntegrationApproval approval, Instant createdAt, List<String> failures)
        implements IntegrationApprovalEvent {
    public IntegrationFailedEvent {
        failures = List.copyOf(failures);
    }
}
