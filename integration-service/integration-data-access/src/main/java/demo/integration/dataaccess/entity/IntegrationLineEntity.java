package demo.integration.dataaccess.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import demo.integration.domain.valueobject.IntegrationLineId;
import java.util.Optional;
import lombok.Builder;

@Builder
public record IntegrationLineEntity(
        IntegrationLineId id,
        ProductId productId,
        CatalogEntryId entryId,
        Optional<Money> sellingPrice,
        Optional<Money> buyingPrice) {}
