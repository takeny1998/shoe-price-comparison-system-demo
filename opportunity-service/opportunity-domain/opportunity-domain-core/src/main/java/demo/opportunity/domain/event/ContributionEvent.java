package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;

import java.time.Instant;

public sealed interface ContributionEvent permits ContributionCompletedEvent, ContributionFailedEvent,
        ContributionCancelledEvent, ContributionReleasedEvent {
    Contribution contribution();
    Instant createdAt();
}
