package demo.product.dataaccess;

import java.util.Optional;
import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.product.domain.entity.Observation;
import java.time.Instant;

final class ObservationDataAccessMapper {
    ObservationSnapshot toSnapshot(final Observation observation) {
        return new ObservationSnapshot(observation.id(), observation.productId(), observation.observedPrice(),
                observation.observedAt(), observation.validUntil(), observation.createdAt(),
                observation.revision(), observation.catalogEntryId());
    }

    Observation toDomain(final ObservationSnapshot snapshot) {
        return new Observation(snapshot.id(), snapshot.productId(), snapshot.price(), snapshot.observedAt(),
                snapshot.validUntil(), snapshot.createdAt(), snapshot.revision(), snapshot.catalogEntryId());
    }
}

record ObservationSnapshot(ObservationId id, ProductId productId, Money price, Instant observedAt,
                           Instant validUntil, Instant createdAt, long revision, Optional<CatalogEntryId> catalogEntryId) {}
