package demo.integration.dataaccess.entity;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.List;
import lombok.Builder;

@Builder
public record IntegrationEntity(
        IntegrationId id,
        ProductId productId,
        ObservationId observationId,
        long revision,
        ProductMarketId market,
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
