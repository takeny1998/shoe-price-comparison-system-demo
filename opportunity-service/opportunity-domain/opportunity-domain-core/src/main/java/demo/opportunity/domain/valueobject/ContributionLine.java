package demo.opportunity.domain.valueobject;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import java.time.Instant;

public record ContributionLine(CatalogEntryId catalogEntryId, Money sellingPrice, Money buyingPrice,
                               Instant authorityAt, Instant validUntil) {}
