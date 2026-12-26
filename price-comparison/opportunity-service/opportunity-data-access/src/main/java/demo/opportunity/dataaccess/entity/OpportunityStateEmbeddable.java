package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import java.util.Optional;
import lombok.Builder;

@Builder
public record OpportunityStateEmbeddable(
        ReplacementId integrationId,
        ProductId productId,
        long revision,
        Optional<Money> sellingPrice,
        Optional<Money> buyingPrice,
        Instant authorityAt,
        Instant validUntil,
        Optional<Instant> invalidatedAt) {}
