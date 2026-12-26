package demo.opportunity.domain.event;

import demo.common.domain.event.DomainEvent;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import java.time.Instant;
import java.util.List;

public abstract class ContributionEvent extends DomainEvent<Contribution> {
    protected ContributionEvent(final Contribution contribution, final Instant createdAt) {
        super(contribution, createdAt);
    }

    protected ContributionEvent(final Contribution contribution, final Instant createdAt, final List<String> failureMessages) {
        super(contribution, createdAt, failureMessages);
    }

    public Contribution contribution() {
        return aggregateRoot();
    }

    public List<Opportunity> changed() {
        return List.of();
    }
}
