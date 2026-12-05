package demo.opportunity.domain;

import demo.common.domain.CatalogEntryId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Contribution.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.valueobject.ContributionStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public final class ContributionDomainServiceImpl implements ContributionDomainService {
    private final Clock clock;
    private final OpportunityDomainService opportunities;

    public ContributionDomainServiceImpl(final Clock clock, final OpportunityDomainService opportunities) {
        this.clock = clock;
        this.opportunities = opportunities;
    }

    @Override
    public ContributionEvent createContribution(final Contribution contribution, final List<Opportunity> current) {
        final Instant now = clock.instant();
        contribution.initialize(now);
        final boolean stale = current.stream().map(Opportunity::state)
                .filter(state -> state.authorityAt() != null)
                .anyMatch(state -> state.authorityAt().isAfter(contribution.authorityAt())
                        || (state.authorityAt().equals(contribution.authorityAt())
                        && state.integratedAt().isAfter(contribution.integratedAt())));
        if (stale) {
            contribution.updateStatus(ContributionStatus.FAILED);
            return new ContributionEvent(contribution, List.of(), List.of("현재 시장 상태보다 오래된 기여입니다."));
        }
        final List<Opportunity> changed = opportunities.applyContribution(contribution, current, now);
        contribution.updateStatus(ContributionStatus.COMPLETED);
        return new ContributionEvent(contribution, changed, List.of());
    }

    @Override
    public ContributionEvent cancelContribution(final Contribution contribution, final List<Opportunity> current) {
        if (contribution.status() == ContributionStatus.CANCELLED) {
            return new ContributionEvent(contribution, List.of(), List.of());
        }
        final List<Opportunity> changed = new ArrayList<>();
        if (contribution.status() == ContributionStatus.COMPLETED) {
            if (contribution.releasedAt() != null) {
                throw new IllegalStateException("공개가 확정된 기여는 보상할 수 없습니다.");
            }
            final Instant compensatedAt = clock.instant();
            for (final OpportunityHistory history : contribution.histories()) {
                current.stream()
                        .filter(opportunity -> opportunity.id().equals(history.opportunityId()))
                        .filter(opportunity -> contribution.observationId().equals(opportunity.state().observationId())
                                && contribution.integratedAt().equals(opportunity.state().integratedAt()))
                        .findFirst()
                        .ifPresent(opportunity -> {
                            opportunity.restore(history, compensatedAt);
                            changed.add(opportunity);
                        });
            }
        } else if (contribution.status() != ContributionStatus.FAILED) {
            throw new IllegalStateException("취소할 수 없는 기여 상태입니다.");
        }
        contribution.updateStatus(ContributionStatus.CANCELLED);
        return new ContributionEvent(contribution, changed, List.of());
    }

    @Override
    public boolean canReleaseProfits(final Contribution contribution) {
        return contribution.status() == ContributionStatus.COMPLETED && contribution.releasedAt() == null;
    }

    @Override
    public ContributionReleasedEvent releaseProfits(final Contribution contribution, final List<CatalogEntryId> affectedEntries,
                                                   final List<Opportunity> current) {
        return opportunities.releaseProfits(contribution, affectedEntries, current, clock.instant());
    }
}
