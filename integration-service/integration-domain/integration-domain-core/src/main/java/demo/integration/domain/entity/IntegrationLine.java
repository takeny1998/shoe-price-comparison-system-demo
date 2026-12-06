package demo.integration.domain.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import java.util.Optional;
import java.util.UUID;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public final class IntegrationLine {
    @EqualsAndHashCode.Include
    private final UUID id;
    private final ProductId productId;
    private final CatalogEntryId entryId;
    private final Optional<Money> sellingPrice;
    private final Optional<Money> buyingPrice;

    public record Draft(ProductId productId, CatalogEntryId entryId,
                        Optional<Money> sellingPrice, Optional<Money> buyingPrice) {
        public IntegrationLine initialize() {
            return new IntegrationLine(UUID.randomUUID(), productId, entryId, sellingPrice, buyingPrice);
        }
    }
}
