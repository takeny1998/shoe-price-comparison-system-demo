package demo.opportunity.domain.valueobject;

import java.util.Optional;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;

public record ContributionLine(ProductId productId, CatalogEntryId catalogEntryId, Optional<Money> sellingPrice, Optional<Money> buyingPrice,
                               Instant authorityAt, Instant validUntil) {}
