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
import lombok.Builder;

public final class IntegrationDataAccessMapper {
    public IntegrationSnapshot toSnapshot(final Integration integration) {
        final IntegrationLine line = integration.line();
        final IntegrationLineSnapshot lineSnapshot = IntegrationLineSnapshot.builder()
                .id(line.lineId())
                .productId(line.productId())
                .entryId(line.entryId())
                .sellingPrice(line.sellingPrice())
                .buyingPrice(line.buyingPrice())
                .build();
        return IntegrationSnapshot.builder()
                .id(integration.integrationId())
                .productId(integration.productId())
                .observationId(integration.observationId())
                .revision(integration.revision())
                .market(integration.market())
                .tradeType(integration.tradeType())
                .line(lineSnapshot)
                .observedAt(integration.observedAt())
                .validUntil(integration.validUntil())
                .createdAt(integration.createdAt())
                .status(integration.status())
                .failures(integration.failures())
                .build();
    }

    public Integration toDomain(final IntegrationSnapshot snapshot) {
        final IntegrationLineSnapshot line = snapshot.line();
        final IntegrationLine restored = IntegrationLine.builder()
                .id(line.id())
                .productId(line.productId())
                .entryId(line.entryId())
                .sellingPrice(line.sellingPrice())
                .buyingPrice(line.buyingPrice())
                .build();
        return Integration.builder()
                .id(snapshot.id())
                .productId(snapshot.productId())
                .observationId(snapshot.observationId())
                .revision(snapshot.revision())
                .market(snapshot.market())
                .tradeType(snapshot.tradeType())
                .line(restored)
                .observedAt(snapshot.observedAt())
                .validUntil(snapshot.validUntil())
                .createdAt(snapshot.createdAt())
                .status(snapshot.status())
                .failures(snapshot.failures())
                .build();
    }

    @Builder
    public record IntegrationSnapshot(IntegrationId id, ProductId productId, ObservationId observationId, long revision,
                               ProductMarketId market, TradeType tradeType, IntegrationLineSnapshot line, Instant observedAt,
                               Instant validUntil, Instant createdAt, IntegrationStatus status, List<String> failures) {
        public IntegrationSnapshot {
            failures = List.copyOf(failures);
        }
    }

    @Builder
    public record IntegrationLineSnapshot(IntegrationLineId id, ProductId productId, CatalogEntryId entryId,
                                   Optional<Money> sellingPrice, Optional<Money> buyingPrice) {}
}
