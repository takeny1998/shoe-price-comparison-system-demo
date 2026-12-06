package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import java.util.List;

public record ContributionCompletedEvent(Contribution contribution, List<Opportunity> changed)
        implements ContributionEvent {
    public ContributionCompletedEvent {
        changed = List.copyOf(changed);
    }
}
