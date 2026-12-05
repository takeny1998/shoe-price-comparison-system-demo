package demo.integration.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;
import demo.integration.domain.valueobject.IntegrationLineId;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.integration.domain.valueobject.TrackingId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class IntegrationDataAccessMapper {
    public record LineSnapshot(UUID id, UUID entryId, BigDecimal sell, BigDecimal buy) {}
    public record Snapshot(UUID id, UUID trackingId, UUID observationId, long revision, String marketCode,
                           String marketProductCode, TradeType tradeType, List<LineSnapshot> lines, Instant validUntil,
                           Instant observedAt, IntegrationStatus status, Instant createdAt, List<String> failureMessages) {
        public Snapshot {
            lines = List.copyOf(lines);
            failureMessages = List.copyOf(failureMessages);
        }
    }

    public Snapshot toSnapshot(Integration integration) {
        return new Snapshot(integration.id().value(), integration.trackingId().value(), integration.observationId().value(),
                integration.revision(), integration.marketId().marketCode(), integration.marketId().marketProductCode(),
                integration.tradeType(), integration.lines().stream().map(line -> new LineSnapshot(line.id().value(),
                        line.entryId().value(), line.maxSellingPrice() == null ? null : line.maxSellingPrice().amount(),
                        line.minBuyingPrice() == null ? null : line.minBuyingPrice().amount())).toList(),
                integration.validUntil(), integration.observedAt(), integration.status(), integration.createdAt(),
                integration.failureMessages());
    }

    public Integration toDomain(Snapshot snapshot) {
        return new Integration(new IntegrationId(snapshot.id()), new TrackingId(snapshot.trackingId()),
                new ObservationId(snapshot.observationId()), snapshot.revision(),
                new ProductMarketId(snapshot.marketCode(), snapshot.marketProductCode()), snapshot.tradeType(),
                snapshot.lines().stream().map(line -> new IntegrationLine(new IntegrationLineId(line.id()),
                        new CatalogEntryId(line.entryId()), line.sell() == null ? null : new Money(line.sell()),
                        line.buy() == null ? null : new Money(line.buy()))).toList(), snapshot.validUntil(),
                snapshot.observedAt(), snapshot.status(), snapshot.createdAt(), snapshot.failureMessages());
    }
}
