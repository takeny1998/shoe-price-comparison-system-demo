package demo.product.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import java.util.Optional;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;

import java.time.Instant;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

@Accessors(fluent = true)
public final class Observation extends AggregateRoot<ObservationId> {
    @Getter
    private final ProductId productId;
    @Getter
    private final Money observedPrice;
    @Getter
    private final Instant observedAt;
    @Getter
    private final Instant validUntil;
    @Getter
    private @Nullable Instant createdAt;
    @Getter
    private long revision;
    @Getter
    private Optional<CatalogEntryId> catalogEntryId;

    @Builder
    public Observation(final ObservationId id, final ProductId productId, final Money observedPrice,
                       final Instant observedAt, final Instant validUntil, final @Nullable Instant createdAt,
                       final long revision, final Optional<CatalogEntryId> catalogEntryId) {
        super(id);
        this.productId = productId;
        this.observedPrice = observedPrice;
        this.observedAt = observedAt;
        this.validUntil = validUntil;
        this.createdAt = createdAt;
        this.revision = revision;
        this.catalogEntryId = catalogEntryId;
    }

    public void initialize(final Instant createdAt) {
        this.createdAt = createdAt;
        revision = 0;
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
