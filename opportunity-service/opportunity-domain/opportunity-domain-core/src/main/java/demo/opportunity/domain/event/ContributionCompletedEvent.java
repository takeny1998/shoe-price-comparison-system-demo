package demo.opportunity.domain.event;

import lombok.Builder;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import java.time.Instant;
import java.util.List;
import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class ContributionCompletedEvent extends ContributionEvent {
    private final List<Opportunity> changed;

    @Builder
    public ContributionCompletedEvent(final Contribution contribution, final List<Opportunity> changed, final Instant createdAt) {
        super(contribution, createdAt);
        this.changed = List.copyOf(changed);
    }
}
