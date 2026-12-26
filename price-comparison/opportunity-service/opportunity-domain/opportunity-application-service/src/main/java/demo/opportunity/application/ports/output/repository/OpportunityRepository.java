package demo.opportunity.application.ports.output.repository;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.util.List;

public interface OpportunityRepository {
    void saveOpportunities(List<Opportunity> opportunities);

    List<Opportunity> findAllByMarket(ProductMarketId marketId);

    List<Opportunity> findAllByCatalogEntries(List<CatalogEntryId> entryIds);

    List<Opportunity> findAllByIds(List<OpportunityId> opportunityIds);
}
