package demo.opportunity.dataaccess.entity;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import java.util.Optional;
import lombok.Builder;

@Builder
public record OpportunityStateEmbeddable(
        IntegrationId integrationId,
        ProductId productId,
        ObservationId observationId,
        Optional<Money> sellingPrice,
        Optional<Money> buyingPrice,
        Instant authorityAt,
        Instant integratedAt,
        Instant validUntil,
        Optional<Instant> invalidatedAt) {}
