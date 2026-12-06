package demo.opportunity.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.util.Optional;

public final class OpportunityDataAccessMapper {
    public OpportunitySnapshot toSnapshot(final Opportunity opportunity) {
        return new OpportunitySnapshot(opportunity.id(), opportunity.marketId(), opportunity.entryId(), opportunity.state());
    }

    public Opportunity toDomain(final OpportunitySnapshot snapshot) {
        return new Opportunity(snapshot.id(), snapshot.marketId(), snapshot.entryId(), snapshot.state());
    }

    public record OpportunitySnapshot(OpportunityId id, ProductMarketId marketId, CatalogEntryId entryId, Optional<Opportunity.State> state) {}
}
