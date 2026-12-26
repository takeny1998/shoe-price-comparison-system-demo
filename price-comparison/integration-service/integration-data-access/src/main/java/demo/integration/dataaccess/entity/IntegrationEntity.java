package demo.integration.dataaccess.entity;

import demo.common.domain.valueobject.ReplacementId;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

@Builder
public record IntegrationEntity(
        ReplacementId id,
        ProductId productId,
        CollectionId observationId,
        long revision,
        String marketCode,
        TradeType tradeType,
        IntegrationLineEntity line,
        Instant observedAt,
        Instant validUntil,
        Instant createdAt,
        IntegrationStatus status,
        List<String> failures) {
    public IntegrationEntity {
        failures = List.copyOf(failures);
    }
}
