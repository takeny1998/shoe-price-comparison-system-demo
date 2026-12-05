package demo.opportunity.domain.service;

import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.entity.OpportunityHistory;
import demo.opportunity.domain.event.ContributionReleasedEvent;

import java.time.Instant;
import java.util.List;

public interface OpportunityDomainService {
    List<OpportunityHistory> applyContribution(Contribution contribution, List<Opportunity> opportunities, Instant at);
    ContributionReleasedEvent releaseProfits(Contribution contribution, List<Opportunity> eligible, Instant at);
}
