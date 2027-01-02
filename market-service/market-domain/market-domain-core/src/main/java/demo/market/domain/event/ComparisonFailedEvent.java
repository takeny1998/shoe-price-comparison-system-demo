package demo.market.domain.event;

import demo.market.domain.entity.Comparison;

import lombok.Builder;

import java.time.Instant;
import java.util.List;

public final class ComparisonFailedEvent extends ComparisonEvent {
    @Builder
    public ComparisonFailedEvent(
            final Comparison comparison,
            final Instant createdAt,
            final List<String> failureMessages) {
        super(comparison, createdAt, failureMessages);
    }
}
