package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;

import java.time.Instant;

public record ContributionCancelledEvent(Contribution contribution, Instant createdAt) implements ContributionEvent {}
