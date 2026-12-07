package demo.integration.domain.entity;

import demo.common.domain.entity.BaseEntity;

import demo.integration.domain.valueobject.IntegrationLineId;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import java.util.Optional;
import java.util.UUID;
import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.Builder;

@Getter
@Accessors(fluent = true)
public final class IntegrationLine extends BaseEntity<IntegrationLineId> {
    private final ProductId productId;
    private final CatalogEntryId entryId;
    private final Optional<Money> sellingPrice;
    private final Optional<Money> buyingPrice;

    @Builder
    public IntegrationLine(final IntegrationLineId id, final ProductId productId, final CatalogEntryId entryId,
                           final Optional<Money> sellingPrice, final Optional<Money> buyingPrice) {
        super(id);
        this.productId = productId;
        this.entryId = entryId;
        this.sellingPrice = sellingPrice;
        this.buyingPrice = buyingPrice;
    }

    @Builder
    public record Draft(ProductId productId, CatalogEntryId entryId,
                        Optional<Money> sellingPrice, Optional<Money> buyingPrice) {
        public IntegrationLine initialize() {
            return new IntegrationLine(new IntegrationLineId(UUID.randomUUID()), productId, entryId, sellingPrice, buyingPrice);
        }
    }
}
