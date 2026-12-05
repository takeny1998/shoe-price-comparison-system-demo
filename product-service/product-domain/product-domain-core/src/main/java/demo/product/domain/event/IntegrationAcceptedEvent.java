package demo.product.domain.event;

import demo.product.domain.entity.IntegrationApproval;

import java.time.Instant;

public record IntegrationAcceptedEvent(IntegrationApproval approval, Instant createdAt) implements IntegrationApprovalEvent {
    @Override
    public java.util.List<String> failureMessages() {
        return java.util.List.of();
    }
}
