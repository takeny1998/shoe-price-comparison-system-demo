package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;
import java.util.List;

public record ContributionFailedEvent(Contribution contribution, List<String> failures)
        implements ContributionEvent {
    public ContributionFailedEvent {
        failures = List.copyOf(failures);
    }
}
