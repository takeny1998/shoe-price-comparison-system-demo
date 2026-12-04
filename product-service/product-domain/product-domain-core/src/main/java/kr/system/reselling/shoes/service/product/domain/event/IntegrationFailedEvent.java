package kr.system.reselling.shoes.service.product.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.product.domain.entity.IntegrationApproval;
import lombok.Builder;

import java.time.Instant;
import java.util.List;

public class IntegrationFailedEvent extends IntegrationApprovalEvent {

    @Builder
    public IntegrationFailedEvent(final @NonNull IntegrationApproval integrationApproval,
                                  final @NonNull Instant createdAt,
                                  final @NonNull List<String> failureMessages) {
        super(integrationApproval, createdAt, failureMessages);
    }
}
