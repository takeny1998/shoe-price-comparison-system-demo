package demo.opportunity.application.ports.output;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.ProductMarketId;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.util.List;

public interface OpportunityRepository {
    void saveOpportunities(List<Opportunity> opportunities);

    List<Opportunity> findAllByMarket(ProductMarketId marketId);

    List<Opportunity> findAllByCatalogEntries(List<CatalogEntryId> entryIds);

    List<Opportunity> findAllByIds(List<OpportunityId> opportunityIds);
}
