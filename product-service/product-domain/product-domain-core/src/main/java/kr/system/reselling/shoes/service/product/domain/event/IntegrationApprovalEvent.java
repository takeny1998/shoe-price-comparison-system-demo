package kr.system.reselling.shoes.service.product.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.event.DomainEvent;
import kr.system.reselling.shoes.service.product.domain.entity.IntegrationApproval;

import java.time.Instant;
import java.util.List;

public abstract class IntegrationApprovalEvent extends DomainEvent<IntegrationApproval> {

    protected IntegrationApprovalEvent(final @NonNull IntegrationApproval integrationApproval,
                                       final @NonNull Instant createdAt) {
        super(integrationApproval, createdAt);
    }

    protected IntegrationApprovalEvent(final @NonNull IntegrationApproval integrationApproval,
                                       final @NonNull Instant createdAt,
                                       final @NonNull List<String> failureMessages) {
        super(integrationApproval, createdAt, failureMessages);
    }

    public @NonNull IntegrationApproval getIntegrationApproval() {
        return getAggregateRoot();
    }
}
