package demo.integration.domain.entity;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import java.util.UUID;

public record IntegrationLine(UUID id, CatalogEntryId entryId, Money sellingPrice, Money buyingPrice) {
    public IntegrationLine initialize() {
        return new IntegrationLine(UUID.randomUUID(), entryId, sellingPrice, buyingPrice);
    }
}
