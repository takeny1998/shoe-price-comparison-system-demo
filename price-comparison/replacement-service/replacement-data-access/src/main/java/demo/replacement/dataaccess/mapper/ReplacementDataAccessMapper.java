package demo.replacement.dataaccess.mapper;

import demo.replacement.dataaccess.entity.ReplacementEntity;
import demo.replacement.domain.entity.Replacement;

public final class ReplacementDataAccessMapper {
    public ReplacementEntity toEntity(final Replacement replacement) {
        return ReplacementEntity.builder()
                .id(replacement.replacementId())
                .productId(replacement.productId())
                .collectionId(replacement.collectionId())
                .revision(replacement.revision())
                .marketCode(replacement.marketCode())
                .tradeType(replacement.tradeType())
                .itemId(replacement.itemId())
                .price(replacement.price())
                .collectedAt(replacement.collectedAt())
                .validUntil(replacement.validUntil())
                .createdAt(replacement.createdAt())
                .status(replacement.status())
                .failureMessages(replacement.failureMessages())
                .build();
    }

    public Replacement toDomain(final ReplacementEntity entity) {
        return Replacement.builder()
                .id(entity.id())
                .productId(entity.productId())
                .collectionId(entity.collectionId())
                .revision(entity.revision())
                .marketCode(entity.marketCode())
                .tradeType(entity.tradeType())
                .itemId(entity.itemId())
                .price(entity.price())
                .collectedAt(entity.collectedAt())
                .validUntil(entity.validUntil())
                .createdAt(entity.createdAt())
                .status(entity.status())
                .failureMessages(entity.failureMessages())
                .build();
    }
}
