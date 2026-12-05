package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;

import java.time.Instant;
import java.util.List;

public record ContributionFailedEvent(Contribution contribution, List<String> failureMessages, Instant createdAt) implements ContributionEvent {}
