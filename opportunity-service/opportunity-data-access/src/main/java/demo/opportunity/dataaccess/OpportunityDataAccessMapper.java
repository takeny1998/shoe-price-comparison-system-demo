package demo.opportunity.dataaccess;

import java.util.Optional;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.OpportunityId;

final class OpportunityDataAccessMapper {
    OpportunitySnapshot toSnapshot(final Opportunity opportunity) {
        return new OpportunitySnapshot(opportunity.id(), opportunity.marketId(), opportunity.entryId(), opportunity.state());
    }

    Opportunity toDomain(final OpportunitySnapshot snapshot) {
        return new Opportunity(snapshot.id(), snapshot.marketId(), snapshot.entryId(), snapshot.state());
    }
}

record OpportunitySnapshot(OpportunityId id, ProductMarketId marketId, CatalogEntryId entryId, Optional<Opportunity.State> state) {}
