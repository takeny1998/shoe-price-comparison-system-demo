package demo.product.dataaccess.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import java.time.Instant;
import java.util.Optional;
import lombok.Builder;

@Builder
public record ObservationEntity(
        ObservationId id,
        ProductId productId,
        Money price,
        Instant observedAt,
        Instant validUntil,
        Instant createdAt,
        long revision,
        Optional<CatalogEntryId> catalogEntryId) {}
