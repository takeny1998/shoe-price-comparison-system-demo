package demo.opportunity.application.ports.output.repository;

import demo.opportunity.application.ports.output.message.OpportunityOutbox.ContributionResponse;
import demo.opportunity.domain.entity.Contribution;
import demo.opportunity.domain.entity.Opportunity;

import java.util.List;

@FunctionalInterface
public interface ContributionCommitPort {
    void commit(Contribution contribution, List<Opportunity> changedMarkets, ContributionResponse response);
}
