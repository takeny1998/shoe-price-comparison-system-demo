package demo.product.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.product.domain.entity.Observation;
import java.time.Instant;
import java.util.Optional;

public final class ObservationDataAccessMapper {
    public ObservationSnapshot toSnapshot(final Observation observation) {
        return new ObservationSnapshot(observation.id(), observation.productId(), observation.observedPrice(),
                observation.observedAt(), observation.validUntil(), observation.createdAt(),
                observation.revision(), observation.catalogEntryId());
    }

    public Observation toDomain(final ObservationSnapshot snapshot) {
        return new Observation(snapshot.id(), snapshot.productId(), snapshot.price(), snapshot.observedAt(),
                snapshot.validUntil(), snapshot.createdAt(), snapshot.revision(), snapshot.catalogEntryId());
    }

    public record ObservationSnapshot(ObservationId id, ProductId productId, Money price, Instant observedAt,
                               Instant validUntil, Instant createdAt, long revision, Optional<CatalogEntryId> catalogEntryId) {}
}
