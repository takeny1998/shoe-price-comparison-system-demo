package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import java.util.List;

public record ContributionCancelledEvent(Contribution contribution, List<Opportunity> changed)
        implements ContributionEvent {
    public ContributionCancelledEvent {
        changed = List.copyOf(changed);
    }
}
