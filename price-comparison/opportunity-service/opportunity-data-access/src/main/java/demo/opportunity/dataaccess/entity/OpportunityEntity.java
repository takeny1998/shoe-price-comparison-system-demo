package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.ProductId;
import demo.opportunity.domain.valueobject.OpportunityId;
import java.util.Optional;
import lombok.Builder;

@Builder
public record OpportunityEntity(
        OpportunityId id,
        ProductId productId,
        String marketCode,
        ItemId entryId,
        Optional<OpportunityStateEmbeddable> state) {}
