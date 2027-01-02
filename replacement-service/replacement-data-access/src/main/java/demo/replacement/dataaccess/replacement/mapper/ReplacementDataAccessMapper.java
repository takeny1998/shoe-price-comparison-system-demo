package demo.replacement.dataaccess.replacement.mapper;

import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ItemId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.PriceValidityPeriod;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ReplacementId;
import demo.replacement.dataaccess.replacement.entity.ReplacementEntity;
import demo.replacement.domain.entity.Replacement;

import org.springframework.stereotype.Component;

@Component
public final class ReplacementDataAccessMapper {
    public ReplacementEntity toEntity(final Replacement source) {
        return ReplacementEntity.builder()
                .id(source.replacementId().value())
                .productId(source.productId().value())
                .collectionId(source.collectionId().value())
                .revision(source.revision())
                .marketCode(source.marketCode())
                .tradeType(source.tradeType())
                .itemId(source.itemId().value())
                .price(source.price().amount())
                .collectedAt(source.period().collectedAt())
                .validUntil(source.period().validUntil())
                .createdAt(source.createdAt())
                .status(source.status())
                .failureMessages(source.failureMessages())
                .build();
    }

    public Replacement toDomain(final ReplacementEntity entity) {
        return Replacement.builder()
                .id(new ReplacementId(entity.id()))
                .productId(new ProductId(entity.productId()))
                .collectionId(new CollectionId(entity.collectionId()))
                .revision(entity.revision())
                .marketCode(entity.marketCode())
                .tradeType(entity.tradeType())
                .itemId(new ItemId(entity.itemId()))
                .price(new Money(entity.price()))
                .period(new PriceValidityPeriod(entity.collectedAt(), entity.validUntil()))
                .createdAt(entity.createdAt())
                .status(entity.status())
                .failureMessages(entity.failureMessages())
                .build();
    }
}
