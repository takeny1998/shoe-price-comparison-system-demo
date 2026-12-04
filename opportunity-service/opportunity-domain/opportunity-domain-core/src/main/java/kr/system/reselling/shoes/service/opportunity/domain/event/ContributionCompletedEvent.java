package kr.system.reselling.shoes.service.opportunity.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
public final class ContributionCompletedEvent extends ContributionEvent {

    @Builder
    public ContributionCompletedEvent(final @NonNull Contribution contribution,
                                      final @NonNull Instant createdAt) {
        super(contribution, createdAt);
    }
}
