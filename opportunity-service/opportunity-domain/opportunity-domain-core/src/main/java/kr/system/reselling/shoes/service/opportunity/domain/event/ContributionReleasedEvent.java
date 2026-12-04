package kr.system.reselling.shoes.service.opportunity.domain.event;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.opportunity.domain.entity.Contribution;
import kr.system.reselling.shoes.service.opportunity.domain.entity.Profit;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.List;

@Getter
public final class ContributionReleasedEvent extends ContributionEvent {

    private final List<Profit> profits;

    @Builder
    public ContributionReleasedEvent(final @NonNull Contribution contribution,
                                     final @NonNull List<Profit> profits,
                                     final @NonNull Instant createdAt) {
        super(contribution, createdAt);
        this.profits = List.copyOf(profits);
    }
}
