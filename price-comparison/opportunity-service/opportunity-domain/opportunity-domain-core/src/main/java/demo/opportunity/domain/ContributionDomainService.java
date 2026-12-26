package demo.opportunity.domain;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ReplacementId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.event.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.event.ContributionEvent;
import demo.common.domain.valueobject.ContributionStatus;
import java.util.List;
import java.util.Map;

public interface ContributionDomainService {
    ContributionEvent createContribution(Contribution contribution, List<Opportunity> current);

    ContributionEvent cancelContribution(Contribution contribution, List<Opportunity> current,
                                         Map<ReplacementId, ContributionStatus> predecessorStatuses);

    boolean canReleaseProfits(Contribution contribution);

    ContributionReleasedEvent releaseProfits(Contribution contribution, List<ItemId> affectedEntries,
                                            List<Opportunity> current);

}
