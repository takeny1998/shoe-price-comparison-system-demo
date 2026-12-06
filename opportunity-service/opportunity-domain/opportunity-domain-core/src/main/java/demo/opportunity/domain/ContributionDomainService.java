package demo.opportunity.domain;

import demo.opportunity.domain.entity.Contribution.Draft;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.event.ContributionEvent;
import demo.common.domain.valueobject.ContributionStatus;
import java.util.List;
import java.util.Map;

public interface ContributionDomainService {
    ContributionEvent createContribution(Draft draft, List<Opportunity> current);

    ContributionEvent cancelContribution(Contribution contribution, List<Opportunity> current,
                                         Map<IntegrationId, ContributionStatus> predecessorStatuses);

    boolean canReleaseProfits(Contribution contribution);

    ContributionReleasedEvent releaseProfits(Contribution contribution, List<CatalogEntryId> affectedEntries,
                                            List<Opportunity> current);

}
