package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.ProductId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;
import lombok.Builder;

@Builder
public record ProfitEntity(
        ProfitId id,
        ItemId entryId,
        String sellingMarketCode,
        String buyingMarketCode,
        ProductId sellingProductId,
        ProductId buyingProductId,
        ReplacementId sellingReplacementId,
        ReplacementId buyingReplacementId,
        Money sellingPrice,
        Money buyingPrice,
        Money amount,
        Instant createdAt) {}
