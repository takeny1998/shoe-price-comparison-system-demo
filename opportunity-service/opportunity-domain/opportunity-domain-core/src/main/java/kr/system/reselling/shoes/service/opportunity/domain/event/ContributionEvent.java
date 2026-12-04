package kr.system.reselling.shoes.service.opportunity.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.event.DomainEvent;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;

import java.time.Instant;
import java.util.List;

public abstract class ContributionEvent extends DomainEvent<Contribution> {

    protected ContributionEvent(final @NonNull Contribution aggregateRoot, final @NonNull Instant createdAt) {
        super(aggregateRoot, createdAt);
    }

    protected ContributionEvent(final @NonNull Contribution aggregateRoot,
                                final @NonNull Instant createdAt,
                                final @NonNull List<String> failureMessages) {
        super(aggregateRoot, createdAt, failureMessages);
    }

    public Contribution getContribution() {
        return super.getAggregateRoot();
    }

}
