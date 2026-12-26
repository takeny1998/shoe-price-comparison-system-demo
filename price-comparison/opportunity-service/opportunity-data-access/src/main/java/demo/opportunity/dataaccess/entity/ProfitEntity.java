package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.opportunity.domain.valueobject.ProfitId;
import java.time.Instant;
import lombok.Builder;

@Builder
public record ProfitEntity(
        ProfitId id,
        CatalogEntryId entryId,
        ProductMarketId sellingMarketId,
        ProductMarketId buyingMarketId,
        ProductId sellingProductId,
        ProductId buyingProductId,
        ObservationId sellingObservationId,
        ObservationId buyingObservationId,
        Money sellingPrice,
        Money buyingPrice,
        Money amount,
        Instant createdAt) {}
