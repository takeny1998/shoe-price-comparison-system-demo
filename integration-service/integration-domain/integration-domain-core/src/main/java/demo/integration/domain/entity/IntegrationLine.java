package demo.integration.domain.entity;

import java.util.Optional;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ProductId;
import java.util.UUID;

public record IntegrationLine(UUID id, ProductId productId, CatalogEntryId entryId, Optional<Money> sellingPrice, Optional<Money> buyingPrice) {
    public static IntegrationLine create(final ProductId productId, final CatalogEntryId entryId,
                                         final Optional<Money> sellingPrice, final Optional<Money> buyingPrice) {
        return new IntegrationLine(UUID.randomUUID(), productId, entryId, sellingPrice, buyingPrice);
    }
}
