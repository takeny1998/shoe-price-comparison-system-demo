package demo.integration.dataaccess;

import org.jspecify.annotations.Nullable;
import demo.common.domain.IntegrationId;
import demo.common.domain.ObservationId;
import demo.common.domain.ProductId;
import demo.common.domain.ProductMarketId;
import demo.common.domain.TradeType;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.List;

final class IntegrationDataAccessMapper {
    IntegrationSnapshot toSnapshot(final Integration integration) {
        return new IntegrationSnapshot(integration.id(), integration.productId(), integration.observationId(),
                integration.revision(), integration.market(), integration.tradeType(), integration.line(),
                integration.observedAt(), integration.validUntil(), integration.createdAt(),
                integration.status(), integration.failures());
    }

    Integration toDomain(final IntegrationSnapshot snapshot) {
        return new Integration(snapshot.id(), snapshot.productId(), snapshot.observationId(), snapshot.revision(),
                snapshot.market(), snapshot.tradeType(), snapshot.line(), snapshot.observedAt(), snapshot.validUntil(),
                snapshot.createdAt(), snapshot.status(), snapshot.failures());
    }
}

record IntegrationSnapshot(IntegrationId id, ProductId productId, ObservationId observationId, long revision,
                           ProductMarketId market, TradeType tradeType, IntegrationLine line, Instant observedAt,
                           Instant validUntil, Instant createdAt, @Nullable IntegrationStatus status, List<String> failures) {
    IntegrationSnapshot {
        failures = List.copyOf(failures);
    }
}
