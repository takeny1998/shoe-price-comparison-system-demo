package demo.product.dataaccess.mapper;

import demo.product.dataaccess.entity.ObservationEntity;
import demo.product.domain.entity.Observation;
import demo.product.domain.exception.ProductDomainException;
import java.util.Optional;

public final class ObservationDataAccessMapper {
    public ObservationEntity toEntity(final Observation observation) {
        return ObservationEntity.builder()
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

    public Observation toDomain(final ObservationEntity entity) {
        return Observation.builder()
                .id(entity.id())
                .productId(entity.productId())
                .observedPrice(entity.price())
                .observedAt(entity.observedAt())
                .validUntil(entity.validUntil())
                .createdAt(entity.createdAt())
                .revision(entity.revision())
                .catalogEntryId(entity.catalogEntryId())
                .build();
    }
}
