package kr.system.reselling.shoes.service.opportunity.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import lombok.Builder;

import java.time.Instant;

public final class ContributionCancelledEvent extends ContributionEvent {

    @Builder
    public ContributionCancelledEvent(final @NonNull Contribution contribution,
                                      final @NonNull Instant createdAt) {
        super(contribution, createdAt);
    }
}
