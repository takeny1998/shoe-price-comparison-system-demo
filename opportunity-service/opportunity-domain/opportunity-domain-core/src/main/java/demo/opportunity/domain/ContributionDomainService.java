package demo.opportunity.domain;

import demo.common.domain.CatalogEntryId;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Contribution.ContributionReleasedEvent;
import demo.opportunity.domain.entity.Opportunity;
import java.util.List;

public interface ContributionDomainService {
    ContributionEvent createContribution(Contribution contribution, List<Opportunity> current);

    ContributionEvent cancelContribution(Contribution contribution, List<Opportunity> current);

    boolean canReleaseProfits(Contribution contribution);

    ContributionReleasedEvent releaseProfits(Contribution contribution, List<CatalogEntryId> affectedEntries,
                                            List<Opportunity> current);

    record ContributionEvent(Contribution contribution, List<Opportunity> changed, List<String> failures) {
        public ContributionEvent {
            changed = List.copyOf(changed);
            failures = List.copyOf(failures);
        }
    }
}
