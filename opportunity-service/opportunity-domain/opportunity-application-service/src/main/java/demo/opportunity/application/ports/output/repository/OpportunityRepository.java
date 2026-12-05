package demo.opportunity.application.ports.output.repository;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.OpportunityId;

import java.util.List;
import java.util.Set;

public interface OpportunityRepository {
    List<Opportunity> byMarket(ProductMarketId market);
    List<Opportunity> byIds(Set<OpportunityId> ids);
    List<Opportunity> byEntries(Set<CatalogEntryId> entries);
}
