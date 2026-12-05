package demo.opportunity.domain.service;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.event.ContributionEvent;
import demo.opportunity.domain.event.ContributionReleasedEvent;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface ContributionDomainService {
    ContributionEvent createContribution(Contribution incoming, List<Opportunity> opportunities);
    ContributionEvent cancelContribution(Contribution contribution, List<Opportunity> current,
                                         List<Contribution> inMarketOrder);
    Optional<Contribution> currentForRelease(Opportunity market, List<Contribution> inMarketOrder,
                                             CatalogEntryId catalogOwner, boolean pendingTransfer,
                                             CatalogEntryId interpretedEntry, long interpretedRevision);
    boolean canReleaseProfits(Contribution contribution);
    Set<CatalogEntryId> affectedEntries(Contribution contribution);
    ContributionReleasedEvent releaseProfits(Contribution contribution, List<Opportunity> eligible, Instant at);
}
