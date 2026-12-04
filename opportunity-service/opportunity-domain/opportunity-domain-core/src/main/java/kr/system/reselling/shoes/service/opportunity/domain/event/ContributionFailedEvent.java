package kr.system.reselling.shoes.service.opportunity.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
public final class ContributionFailedEvent extends ContributionEvent {

    private final @NonNull Instant failedAt;

    @Builder
    public ContributionFailedEvent(final @NonNull Contribution contribution,
                                   final @NonNull Instant failedAt,
                                   final @NonNull Instant createdAt,
                                   final @NonNull List<String> failureMessages) {
        super(contribution, createdAt, failureMessages);
        this.failedAt = failedAt;
    }

}
