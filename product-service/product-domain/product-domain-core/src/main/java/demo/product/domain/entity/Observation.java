package demo.product.domain.entity;

import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;

import java.time.Instant;

@Accessors(fluent = true)
@AllArgsConstructor
public final class Observation {
    @Getter
    private final ObservationId id;
    @Getter
    private final ProductId productId;
    @Getter
    private final Money observedPrice;
    @Getter
    private final Instant observedAt;
    @Getter
    private final Instant validUntil;
    @Getter
    private final Instant createdAt;
    @Getter
    private long revision;
    @Getter
    private Optional<CatalogEntryId> catalogEntryId;

    public record Draft(ObservationId id, ProductId productId, Money observedPrice,
                        Instant observedAt, Instant validUntil) {
        public Observation initialize(final Instant createdAt) {
            return new Observation(id, productId, observedPrice, observedAt, validUntil, createdAt, 0, Optional.empty());
        }
    }

    public boolean updateCatalogEntry(final CatalogEntryId interpretedEntryId) {
        if (catalogEntryId.filter(interpretedEntryId::equals).isPresent()) {
            return false;
        }
        catalogEntryId = Optional.of(interpretedEntryId);
        revision++;
        return true;
    }
}
