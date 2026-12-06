package demo.product.domain.entity;

import org.jspecify.annotations.Nullable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.CatalogEntryId;
import demo.common.domain.Money;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;

import java.time.Instant;
import java.util.Objects;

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
    private @Nullable CatalogEntryId catalogEntryId;

    public boolean updateCatalogEntry(final CatalogEntryId interpretedEntryId) {
        if (Objects.equals(catalogEntryId, interpretedEntryId)) {
            return false;
        }
        catalogEntryId = interpretedEntryId;
        revision++;
        return true;
    }
}
