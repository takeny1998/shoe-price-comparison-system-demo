package demo.opportunity.domain.valueobject;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ProductId;
import java.time.Instant;

public record ContributionLine(ProductId productId, CatalogEntryId catalogEntryId, Money sellingPrice, Money buyingPrice,
                               Instant authorityAt, Instant validUntil) {}
