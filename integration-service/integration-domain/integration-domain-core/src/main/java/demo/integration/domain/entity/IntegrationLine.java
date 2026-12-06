package demo.integration.domain.entity;

import org.jspecify.annotations.Nullable;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ProductId;
import java.util.UUID;

public record IntegrationLine(@Nullable UUID id, ProductId productId, CatalogEntryId entryId, @Nullable Money sellingPrice, @Nullable Money buyingPrice) {
    public IntegrationLine initialize() {
        return new IntegrationLine(UUID.randomUUID(), productId, entryId, sellingPrice, buyingPrice);
    }
}
