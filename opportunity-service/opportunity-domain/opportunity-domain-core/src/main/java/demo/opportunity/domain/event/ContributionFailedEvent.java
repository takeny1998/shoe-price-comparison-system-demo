package demo.opportunity.domain.event;

import demo.opportunity.domain.entity.Contribution;
import java.time.Instant;
import java.util.List;

public final class ContributionFailedEvent extends ContributionEvent {
    public ContributionFailedEvent(final Contribution contribution, final List<String> failureMessages, final Instant createdAt) {
        super(contribution, createdAt, failureMessages);
    }
}
