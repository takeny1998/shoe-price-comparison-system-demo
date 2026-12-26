package demo.opportunity.application.ports.output.repository;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.util.List;

public interface OpportunityRepository {
    void saveOpportunities(List<Opportunity> opportunities);

    List<Opportunity> findAllByProductId(ProductId productId);

    List<Opportunity> findAllByCatalogEntries(List<ItemId> entryIds);

    List<Opportunity> findAllByIds(List<OpportunityId> opportunityIds);
}
