package demo.opportunity.domain.valueobject;

import java.util.Optional;
import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ProductId;
import java.time.Instant;

public record ContributionLine(ProductId productId, CatalogEntryId catalogEntryId, Optional<Money> sellingPrice, Optional<Money> buyingPrice,
                               Instant authorityAt, Instant validUntil) {}
