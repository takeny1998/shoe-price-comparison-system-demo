package demo.integration.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.entity.IntegrationLine;
import demo.integration.domain.valueobject.IntegrationLineId;
import demo.integration.domain.valueobject.IntegrationStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class IntegrationDataAccessMapper {
    public IntegrationSnapshot toSnapshot(final Integration integration) {
        final IntegrationLine line = integration.line();
        final IntegrationLineSnapshot lineSnapshot = new IntegrationLineSnapshot(line.id(), line.productId(), line.entryId(),
                line.sellingPrice(), line.buyingPrice());
        return new IntegrationSnapshot(integration.id(), integration.productId(), integration.observationId(),
                integration.revision(), integration.market(), integration.tradeType(), lineSnapshot,
                integration.observedAt(), integration.validUntil(), integration.createdAt(),
                integration.status(), integration.failures());
    }

    public Integration toDomain(final IntegrationSnapshot snapshot) {
        final IntegrationLineSnapshot line = snapshot.line();
        final IntegrationLine restored = new IntegrationLine(line.id(), line.productId(), line.entryId(),
                line.sellingPrice(), line.buyingPrice());
        return new Integration(snapshot.id(), snapshot.productId(), snapshot.observationId(), snapshot.revision(),
                snapshot.market(), snapshot.tradeType(), restored, snapshot.observedAt(), snapshot.validUntil(),
                snapshot.createdAt(), snapshot.status(), snapshot.failures());
    }

    public record IntegrationSnapshot(IntegrationId id, ProductId productId, ObservationId observationId, long revision,
                               ProductMarketId market, TradeType tradeType, IntegrationLineSnapshot line, Instant observedAt,
                               Instant validUntil, Instant createdAt, IntegrationStatus status, List<String> failures) {
        public IntegrationSnapshot {
            failures = List.copyOf(failures);
        }
    }

    public record IntegrationLineSnapshot(IntegrationLineId id, ProductId productId, CatalogEntryId entryId,
                                   Optional<Money> sellingPrice, Optional<Money> buyingPrice) {}
}
