package demo.integration.domain.entity;

import demo.common.domain.entity.BaseEntity;

import demo.integration.domain.valueobject.IntegrationLineId;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ProductId;
import java.util.Optional;
import java.util.UUID;
import lombok.Getter;
import lombok.experimental.Accessors;
import lombok.Builder;
import org.jspecify.annotations.Nullable;
import demo.integration.domain.exception.IntegrationDomainException;

@Getter
@Accessors(fluent = true)
public final class IntegrationLine extends BaseEntity<@Nullable IntegrationLineId> {
    private final ProductId productId;
    private final CatalogEntryId entryId;
    private final Optional<Money> sellingPrice;
    private final Optional<Money> buyingPrice;

    @Builder
    public IntegrationLine(final @Nullable IntegrationLineId id, final ProductId productId, final CatalogEntryId entryId,
                           final Optional<Money> sellingPrice, final Optional<Money> buyingPrice) {
        super(id);
        this.productId = productId;
        this.entryId = entryId;
        this.sellingPrice = sellingPrice;
        this.buyingPrice = buyingPrice;
    }

    public void initialize() {
        setId(new IntegrationLineId(UUID.randomUUID()));
    }

    public IntegrationLineId lineId() {
        return Optional.ofNullable(id()).orElseThrow(
                () -> new IntegrationDomainException("초기화된 통합 행의 ID가 필요합니다."));
    }
}
