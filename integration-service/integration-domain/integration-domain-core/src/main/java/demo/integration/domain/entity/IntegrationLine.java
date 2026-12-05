package demo.integration.domain.entity;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ProductId;
import java.util.UUID;

public record IntegrationLine(UUID id, ProductId productId, CatalogEntryId entryId, Money sellingPrice, Money buyingPrice) {
    public IntegrationLine initialize() {
        return new IntegrationLine(UUID.randomUUID(), productId, entryId, sellingPrice, buyingPrice);
    }
}
