package demo.product.domain.event;

import demo.product.domain.entity.IntegrationApproval;
import java.time.Instant;
import java.util.List;

public sealed interface IntegrationApprovalEvent permits IntegrationAcceptedEvent, IntegrationFailedEvent, IntegrationCancelledEvent {
    IntegrationApproval approval();

    Instant createdAt();

    default List<String> failures() {
        return List.of();
    }
}
