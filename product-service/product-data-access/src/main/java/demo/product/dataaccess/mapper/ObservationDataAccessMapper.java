package demo.product.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.product.domain.entity.Observation;
import demo.product.domain.exception.ProductDomainException;
import java.time.Instant;
import java.util.Optional;
import lombok.Builder;

public final class ObservationDataAccessMapper {
    public ObservationSnapshot toSnapshot(final Observation observation) {
        return ObservationSnapshot.builder()
                .id(observation.id())
                .productId(observation.productId())
                .price(observation.observedPrice())
                .observedAt(observation.observedAt())
                .validUntil(observation.validUntil())
                .createdAt(Optional.ofNullable(observation.createdAt()).orElseThrow(
                        () -> new ProductDomainException("초기화된 관측만 저장할 수 있습니다.")))
                .revision(observation.revision())
                .catalogEntryId(observation.catalogEntryId())
                .build();
    }

    public Observation toDomain(final ObservationSnapshot snapshot) {
        return Observation.builder()
                .id(snapshot.id())
                .productId(snapshot.productId())
                .observedPrice(snapshot.price())
                .observedAt(snapshot.observedAt())
                .validUntil(snapshot.validUntil())
                .createdAt(snapshot.createdAt())
                .revision(snapshot.revision())
                .catalogEntryId(snapshot.catalogEntryId())
                .build();
    }

    @Builder
    public record ObservationSnapshot(ObservationId id, ProductId productId, Money price, Instant observedAt,
                               Instant validUntil, Instant createdAt, long revision, Optional<CatalogEntryId> catalogEntryId) {}
}
