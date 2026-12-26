package demo.market.domain.event;

import demo.market.domain.entity.Comparison;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

public final class ComparisonCompletedEvent extends ComparisonEvent {
    @Builder
    public ComparisonCompletedEvent(final Comparison comparison, final Instant createdAt) {
        super(comparison, createdAt, List.of());
    }
}
