package demo.opportunity.domain;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Opportunity;
import java.time.Instant;
import java.util.List;

public interface OpportunityDomainService {
    List<Opportunity> applyContribution(Contribution contribution, List<Opportunity> current, Instant createdAt);

    ContributionReleasedEvent releaseProfits(Contribution contribution, List<CatalogEntryId> affectedEntries,
                                            List<Opportunity> current, Instant evaluatedAt);
}
