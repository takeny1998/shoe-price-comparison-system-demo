package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import java.util.List;

public sealed interface ContributionEvent permits ContributionCompletedEvent, ContributionFailedEvent, ContributionCancelledEvent {
    Contribution contribution();

    default List<Opportunity> changed() {
        return List.of();
    }

    default List<String> failures() {
        return List.of();
    }
}
