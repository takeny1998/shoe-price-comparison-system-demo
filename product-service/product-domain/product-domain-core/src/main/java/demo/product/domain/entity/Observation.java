package demo.product.domain.entity;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;

import java.time.Instant;
import java.util.Objects;

public final class Observation {
    private final ObservationId id;
    private final ProductId productId;
    private final Money observedPrice;
    private final Instant observedAt;
    private final Instant validUntil;
    private final Instant createdAt;
    private long revision;
    private CatalogEntryId catalogEntryId;

    public Observation(final ObservationId id, final ProductId productId, final Money observedPrice,
                       final Instant observedAt, final Instant validUntil, final Instant createdAt,
                       final long revision, final CatalogEntryId catalogEntryId) {
        this.id = id;
        this.productId = productId;
        this.observedPrice = observedPrice;
        this.observedAt = observedAt;
        this.validUntil = validUntil;
        this.createdAt = createdAt;
        this.revision = revision;
        this.catalogEntryId = catalogEntryId;
    }

    public ObservationId id() { return id; }
    public ProductId productId() { return productId; }
    public Money observedPrice() { return observedPrice; }
    public Instant observedAt() { return observedAt; }
    public Instant validUntil() { return validUntil; }
    public Instant createdAt() { return createdAt; }
    public long revision() { return revision; }
    public CatalogEntryId catalogEntryId() { return catalogEntryId; }

    public boolean updateCatalogEntry(final CatalogEntryId interpretedEntryId) {
        if (Objects.equals(catalogEntryId, interpretedEntryId)) {
            return false;
        }
        catalogEntryId = interpretedEntryId;
        revision++;
        return true;
    }
}
