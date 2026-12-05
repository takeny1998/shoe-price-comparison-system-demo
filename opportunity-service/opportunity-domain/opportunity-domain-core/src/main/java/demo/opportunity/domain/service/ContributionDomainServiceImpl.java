package demo.opportunity.domain.service;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ContributionStatus;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.event.ContributionCancelledEvent;
import demo.opportunity.domain.event.ContributionCompletedEvent;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.event.ContributionFailedEvent;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.valueobject.ContributionLine;
import demo.opportunity.domain.valueobject.OpportunityId;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class ContributionDomainServiceImpl implements ContributionDomainService {
    private final Clock clock;
    private final OpportunityDomainService opportunityDomain;

    public ContributionDomainServiceImpl(Clock clock, OpportunityDomainService opportunityDomain) {
        this.clock = clock;
        this.opportunityDomain = opportunityDomain;
    }

    @Override
    public ContributionEvent createContribution(Contribution incoming, List<Opportunity> opportunities) {
        var now = clock.instant();
        Contribution contribution = incoming.initialize(now);
        boolean stale = opportunities.stream().filter(row -> row.authorityAt() != null)
                .anyMatch(row -> row.authorityAt().isAfter(contribution.authorityAt())
                        || (row.authorityAt().equals(contribution.authorityAt())
                        && row.integratedAt().isAfter(contribution.integratedAt())));
        if (stale) {
            return new ContributionFailedEvent(contribution.updateStatus(ContributionStatus.FAILED, List.of()),
                    List.of("현재 시장의 권위보다 오래된 기여입니다."), now);
        }
        List<OpportunityHistory> histories = opportunityDomain.applyContribution(contribution, opportunities, now);
        return new ContributionCompletedEvent(contribution.updateStatus(ContributionStatus.COMPLETED, histories), now);
    }

    @Override
    public ContributionEvent cancelContribution(Contribution contribution, List<Opportunity> current,
                                                List<Contribution> inMarketOrder) {
        if (contribution.releasedAt() != null) {
            throw new IllegalStateException("공개가 완료된 기여는 취소할 수 없습니다.");
        }
        var now = clock.instant();
        if (contribution.status() == ContributionStatus.COMPLETED) {
            for (Opportunity market : current) {
                Contribution owner = currentContributor(market, inMarketOrder);
                if (owner == null || !owner.id().equals(contribution.id())) {
                    continue;
                }
                OpportunityHistory history = historyOf(contribution, market.id());
                int index = inMarketOrder.lastIndexOf(owner);
                while (history.observationId() != null) {
                    Contribution previous = previousApplied(history, inMarketOrder.subList(0, index));
                    if (previous == null || previous.status() != ContributionStatus.CANCELLED) {
                        break;
                    }
                    history = historyOf(previous, market.id());
                    index = inMarketOrder.lastIndexOf(previous);
                }
                market.restore(history, now);
            }
        }
        return new ContributionCancelledEvent(contribution.updateStatus(ContributionStatus.CANCELLED,
                contribution.histories()), now);
    }

    @Override
    public boolean canReleaseProfits(Contribution contribution) {
        return contribution.status() == ContributionStatus.COMPLETED && contribution.releasedAt() == null;
    }

    @Override
    public Set<CatalogEntryId> affectedEntries(Contribution contribution) {
        LinkedHashSet<CatalogEntryId> entries = new LinkedHashSet<CatalogEntryId>();
        contribution.histories().forEach(history -> entries.add(history.entryId()));
        contribution.lines().forEach(line -> entries.add(line.entryId()));
        return Set.copyOf(entries);
    }

    @Override
    public ContributionReleasedEvent releaseProfits(Contribution contribution, List<Opportunity> eligible, Instant at) {
        return opportunityDomain.releaseProfits(contribution, eligible, at);
    }

    @Override
    public Optional<Contribution> currentForRelease(Opportunity market, List<Contribution> inMarketOrder,
                                                    CatalogEntryId catalogOwner, boolean pendingTransfer,
                                                    CatalogEntryId interpretedEntry, long interpretedRevision) {
        CatalogEntryId entry = market.entryId();
        if (pendingTransfer || !entry.equals(catalogOwner) || !entry.equals(interpretedEntry)) {
            return Optional.empty();
        }
        return Optional.ofNullable(currentContributor(market, inMarketOrder))
                .filter(owner -> owner.revision() == interpretedRevision);
    }

    private static Contribution currentContributor(Opportunity market, List<Contribution> ordered) {
        return ordered.reversed().stream().filter(row -> row.status() == ContributionStatus.COMPLETED
                && row.observationId().equals(market.observationId())
                && row.integratedAt().equals(market.integratedAt()))
                .filter(row -> matchesAppliedState(row, historyOf(row, market.id()), market.isActive(),
                        market.maxSellingPrice(), market.minBuyingPrice()))
                .findFirst().orElse(null);
    }

    private static Contribution previousApplied(OpportunityHistory captured, List<Contribution> earlier) {
        return earlier.reversed().stream().filter(row -> row.observationId().equals(captured.observationId())
                && row.integratedAt().equals(captured.integratedAt()))
                .filter(row -> matchesAppliedState(row, historyOf(row, captured.opportunityId()), captured.active(),
                        captured.maxSellingPrice(), captured.minBuyingPrice()))
                .findFirst().orElse(null);
    }

    private static boolean matchesAppliedState(Contribution contribution, OpportunityHistory before, boolean active,
                                               demo.common.domain.valueobject.Money selling,
                                               demo.common.domain.valueobject.Money buying) {
        if (before == null) {
            return false;
        }
        ContributionLine line = contribution.lines().getFirst();
        boolean used = line.entryId().equals(before.entryId());
        return used == active && Objects.equals(used ? line.sellingPrice() : before.maxSellingPrice(), selling)
                && Objects.equals(used ? line.buyingPrice() : before.minBuyingPrice(), buying);
    }

    private static OpportunityHistory historyOf(Contribution contribution, OpportunityId id) {
        return contribution.histories().stream().filter(history -> history.opportunityId().equals(id))
                .findFirst().orElse(null);
    }
}
