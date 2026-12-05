package demo.opportunity.domain.valueobject;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;

import java.time.Instant;

public record ContributionLine(CatalogEntryId entryId, Money sellingPrice, Money buyingPrice,
                               Instant authorityAt, Instant validUntil) {}
