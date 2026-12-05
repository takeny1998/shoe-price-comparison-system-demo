package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;

import java.time.Instant;

public record ContributionCompletedEvent(Contribution contribution, Instant createdAt) implements ContributionEvent {}
