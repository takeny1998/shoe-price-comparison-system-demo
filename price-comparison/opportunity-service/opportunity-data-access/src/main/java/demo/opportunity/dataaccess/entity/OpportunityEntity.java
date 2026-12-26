package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.util.Optional;
import lombok.Builder;

@Builder
public record OpportunityEntity(
        OpportunityId id,
        ProductMarketId marketId,
        CatalogEntryId entryId,
        Optional<OpportunityStateEmbeddable> state) {}
