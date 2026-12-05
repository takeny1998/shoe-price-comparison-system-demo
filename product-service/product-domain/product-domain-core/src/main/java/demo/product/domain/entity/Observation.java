package demo.product.domain.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.product.domain.valueobject.ProductId;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Observation(ObservationId id, ProductId productId, Money calculatedPrice, boolean inStock,
                          CatalogEntryId catalogEntryId, Instant observedAt, Instant validUntil,
                          Instant createdAt, long revision) {
    public Observation initialize(Instant now, CatalogEntryId entryId) {
        if (id != null) {
            throw new IllegalStateException("이미 초기화된 관측입니다.");
        }
        return new Observation(new ObservationId(UUID.randomUUID()), productId, calculatedPrice, inStock,
                entryId, observedAt, validUntil, now, 1);
    }

    public Observation updateArticleVariants(CatalogEntryId entry) {
        if (Objects.equals(catalogEntryId, entry)) {
            return this;
        }
        return new Observation(id, productId, calculatedPrice, inStock, entry, observedAt, validUntil,
                createdAt, inStock ? revision + 1 : revision);
    }
}
