package demo.opportunity.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.entity.Opportunity;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.util.Optional;
import lombok.Builder;

public final class OpportunityDataAccessMapper {
    public OpportunitySnapshot toSnapshot(final Opportunity opportunity) {
        return OpportunitySnapshot.builder()
                .id(opportunity.opportunityId())
                .marketId(opportunity.marketId())
                .entryId(opportunity.entryId())
                .state(opportunity.state())
                .build();
    }

    public Opportunity toDomain(final OpportunitySnapshot snapshot) {
        return Opportunity.builder()
                .id(snapshot.id())
                .marketId(snapshot.marketId())
                .entryId(snapshot.entryId())
                .state(snapshot.state())
                .build();
    }

    @Builder
    public record OpportunitySnapshot(OpportunityId id, ProductMarketId marketId, CatalogEntryId entryId, Optional<Opportunity.State> state) {}
}
