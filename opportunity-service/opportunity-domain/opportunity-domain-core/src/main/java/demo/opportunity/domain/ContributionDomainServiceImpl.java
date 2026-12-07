package demo.opportunity.domain;

import demo.opportunity.domain.exception.OpportunityDomainException;
import java.util.Optional;
import demo.opportunity.domain.entity.Contribution.Draft;
import lombok.RequiredArgsConstructor;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.event.ContributionCancelledEvent;
import demo.opportunity.domain.event.ContributionCompletedEvent;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.event.ContributionFailedEvent;
import demo.common.domain.valueobject.ContributionStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public final class ContributionDomainServiceImpl implements ContributionDomainService {
    private final Clock clock;
    private final OpportunityDomainService opportunities;

    @Override
    public ContributionEvent createContribution(final Draft draft, final List<Opportunity> current) {
        final Instant now = clock.instant();
        final Instant authorityAt = draft.line().authorityAt();
        final boolean stale = current.stream()
                .filter(opportunity -> opportunity.marketId().equals(draft.marketId()))
                .flatMap(opportunity -> opportunity.state().stream())
                .anyMatch(state -> state.authorityAt().isAfter(authorityAt)
                        || (state.authorityAt().equals(authorityAt) && state.integratedAt().isAfter(draft.integratedAt())));
        if (stale) {
            final Contribution rejected = draft.initialize(ContributionStatus.FAILED, now);
            return ContributionFailedEvent.builder()
                    .contribution(rejected)
                    .failureMessages(List.of("현재 시장 상태보다 오래된 기여입니다."))
                    .createdAt(now)
                    .build();
        }
        final Contribution contribution = draft.initialize(ContributionStatus.COMPLETED, now);
        final List<Opportunity> changed = opportunities.applyContribution(contribution, current, now);
        return ContributionCompletedEvent.builder()
                .contribution(contribution)
                .changed(changed)
                .createdAt(now)
                .build();
    }

    @Override
    public ContributionEvent cancelContribution(final Contribution contribution, final List<Opportunity> current,
                                                 final Map<IntegrationId, ContributionStatus> predecessorStatuses) {
        if (contribution.status() == ContributionStatus.CANCELLED) {
            return ContributionCancelledEvent.builder()
                    .contribution(contribution)
                    .changed(List.of())
                    .createdAt(contribution.createdAt())
                    .build();
        }
        final List<Opportunity> changed = new ArrayList<>();
        Instant cancelledAt = contribution.createdAt();
        if (contribution.status() == ContributionStatus.COMPLETED) {
            if (contribution.releasedAt().isPresent()) {
                throw new OpportunityDomainException("공개가 확정된 기여는 보상할 수 없습니다.");
            }
            final Instant compensatedAt = clock.instant();
            cancelledAt = compensatedAt;
            for (final OpportunityHistory history : contribution.histories()) {
                final Optional<Opportunity> match = current.stream()
                        .filter(candidate -> candidate.id().equals(history.opportunityId()))
                        .filter(candidate -> candidate.state()
                                .filter(applied -> contribution.integrationId().equals(applied.integrationId())).isPresent())
                        .findFirst();
                if (match.isEmpty()) {
                    continue;
                }

                final Opportunity opportunity = match.get();
                if (history.activePrevious().filter(previous ->
                        predecessorStatuses.get(previous.integrationId()) != ContributionStatus.COMPLETED).isPresent()) {
                    opportunity.deactivate(compensatedAt);
                } else {
                    opportunity.restore(history, compensatedAt);
                }
                changed.add(opportunity);
            }
        }
        contribution.updateStatus(ContributionStatus.CANCELLED);
        return ContributionCancelledEvent.builder()
                .contribution(contribution)
                .changed(changed)
                .createdAt(cancelledAt)
                .build();
    }

    @Override
    public boolean canReleaseProfits(final Contribution contribution) {
        return contribution.status() == ContributionStatus.COMPLETED && contribution.releasedAt().isEmpty();
    }

    @Override
    public ContributionReleasedEvent releaseProfits(final Contribution contribution, final List<CatalogEntryId> affectedEntries,
                                                   final List<Opportunity> current) {
        return opportunities.releaseProfits(contribution, affectedEntries, current, clock.instant());
    }
}
