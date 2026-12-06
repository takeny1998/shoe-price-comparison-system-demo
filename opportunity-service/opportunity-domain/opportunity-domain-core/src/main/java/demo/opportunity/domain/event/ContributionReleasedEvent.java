package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Profit;
import java.time.Instant;
import java.util.List;

public record ContributionReleasedEvent(Contribution contribution, List<Profit> profits, Instant evaluatedAt) {
    public ContributionReleasedEvent {
        profits = List.copyOf(profits);
    }
}
