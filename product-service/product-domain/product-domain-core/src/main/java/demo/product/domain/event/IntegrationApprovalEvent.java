package demo.product.domain.event;

import demo.product.domain.entity.IntegrationApproval;

import java.time.Instant;
import java.util.List;

public sealed interface IntegrationApprovalEvent permits IntegrationAcceptedEvent, IntegrationFailedEvent {
    IntegrationApproval approval();
    Instant createdAt();
    List<String> failureMessages();
}
