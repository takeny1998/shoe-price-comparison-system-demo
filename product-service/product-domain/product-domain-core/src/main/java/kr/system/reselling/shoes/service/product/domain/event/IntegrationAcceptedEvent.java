package kr.system.reselling.shoes.service.product.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.entity.IntegrationApproval;
import lombok.Builder;

import java.time.Instant;

public class IntegrationAcceptedEvent extends IntegrationApprovalEvent {

    @Builder
    public IntegrationAcceptedEvent(final @NonNull IntegrationApproval integrationApproval, final @NonNull Instant createdAt) {
        super(integrationApproval, createdAt);
    }

}
