package demo.integration.domain.entity;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.Money;
import demo.integration.domain.valueobject.IntegrationLineId;

import java.util.UUID;

public record IntegrationLine(IntegrationLineId id, CatalogEntryId entryId, Money maxSellingPrice, Money minBuyingPrice) {
    public IntegrationLine initialize() {
        if (id != null) {
            throw new IllegalStateException("이미 초기화된 통합 항목입니다.");
        }
        return new IntegrationLine(new IntegrationLineId(UUID.randomUUID()), entryId, maxSellingPrice, minBuyingPrice);
    }
}
