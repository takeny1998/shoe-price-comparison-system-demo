package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Profit;
import java.time.Instant;
import java.util.List;
import lombok.Getter;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
public final class ContributionReleasedEvent extends ContributionEvent {
    private final List<Profit> profits;

    public ContributionReleasedEvent(final Contribution contribution, final List<Profit> profits, final Instant evaluatedAt) {
        super(contribution, evaluatedAt);
        this.profits = List.copyOf(profits);
    }

    public Instant evaluatedAt() {
        return createdAt();
    }
}
