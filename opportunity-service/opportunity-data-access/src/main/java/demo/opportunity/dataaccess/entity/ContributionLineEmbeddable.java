package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import java.util.Optional;
import lombok.Builder;

@Builder
public record ContributionLineEmbeddable(
        ProductId productId,
        CatalogEntryId catalogEntryId,
        Optional<Money> sellingPrice,
        Optional<Money> buyingPrice,
        Instant authorityAt,
        Instant validUntil) {}
