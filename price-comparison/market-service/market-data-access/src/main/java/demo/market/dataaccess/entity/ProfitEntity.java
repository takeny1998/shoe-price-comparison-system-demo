package demo.market.dataaccess.entity;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.domain.valueobject.UpdateId;
import demo.common.domain.valueobject.ProductId;
import demo.market.domain.valueobject.ProfitId;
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
        UpdateId sellingUpdateId,
        UpdateId buyingUpdateId,
        Money sellingPrice,
        Money buyingPrice,
        Money amount,
        Instant createdAt) {}
