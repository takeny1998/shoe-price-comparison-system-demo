package demo.market.dataaccess.entity;

import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.market.domain.valueobject.ProfitId;
import demo.market.domain.valueobject.UpdateId;
import lombok.Builder;

@Builder
public record ProfitEntity(
        ProfitId id,
        ItemId itemId,
        UpdateId buyingUpdateId,
        UpdateId sellingUpdateId,
        String buyingMarketCode,
        String sellingMarketCode,
        Money buyingPrice,
        Money sellingPrice,
        Money amount) {}
