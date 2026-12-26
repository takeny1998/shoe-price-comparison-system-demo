package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import java.util.Optional;
import lombok.Builder;

@Builder
public record OpportunityStateEmbeddable(
        ReplacementId integrationId,
        ProductId productId,
        CollectionId observationId,
        Optional<Money> sellingPrice,
        Optional<Money> buyingPrice,
        Instant authorityAt,
        Instant integratedAt,
        Instant validUntil,
        Optional<Instant> invalidatedAt) {}
