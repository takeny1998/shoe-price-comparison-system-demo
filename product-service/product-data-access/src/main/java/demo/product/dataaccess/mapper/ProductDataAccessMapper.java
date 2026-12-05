package demo.product.dataaccess.mapper;

import demo.common.domain.valueobject.CatalogEntryId;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.Money;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.TradeType;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.entity.Observation;
import demo.product.domain.entity.Product;
import demo.product.domain.valueobject.IntegrationAcceptanceId;
import demo.product.domain.valueobject.ProductId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class ProductDataAccessMapper {
    public record ProductSnapshot(UUID id, String marketCode, String marketProductCode, TradeType tradeType,
                                  UUID currentObservationId, String bindingText) {}
    public record ObservationSnapshot(UUID id, UUID productId, BigDecimal price, boolean inStock, UUID entryId,
                                      Instant observedAt, Instant validUntil, Instant createdAt, long revision) {}
    public record ApprovalSnapshot(UUID id, UUID observationId, String marketCode, String marketProductCode,
                                   Instant observationObservedAt, UUID integrationId, Instant integrationCreatedAt,
                                   IntegrationApprovalStatus status, Instant createdAt) {}

    public ProductSnapshot toSnapshot(Product product, String bindingText) {
        return new ProductSnapshot(product.id().value(), product.marketId().marketCode(),
                product.marketId().marketProductCode(), product.tradeType(), product.currentObservationId().value(),
                bindingText);
    }

    public Product toDomain(ProductSnapshot snapshot) {
        return new Product(new ProductId(snapshot.id()), new ProductMarketId(snapshot.marketCode(),
                snapshot.marketProductCode()), snapshot.tradeType(), new ObservationId(snapshot.currentObservationId()));
    }

    public ObservationSnapshot toSnapshot(Observation observation) {
        return new ObservationSnapshot(observation.id().value(), observation.productId().value(),
                observation.calculatedPrice().amount(), observation.inStock(),
                observation.catalogEntryId() == null ? null : observation.catalogEntryId().value(),
                observation.observedAt(), observation.validUntil(), observation.createdAt(), observation.revision());
    }

    public Observation toDomain(ObservationSnapshot snapshot) {
        return new Observation(new ObservationId(snapshot.id()), new ProductId(snapshot.productId()),
                new Money(snapshot.price()), snapshot.inStock(),
                snapshot.entryId() == null ? null : new CatalogEntryId(snapshot.entryId()),
                snapshot.observedAt(), snapshot.validUntil(), snapshot.createdAt(), snapshot.revision());
    }

    public ApprovalSnapshot toSnapshot(IntegrationApproval approval) {
        return new ApprovalSnapshot(approval.id().value(), approval.observationId().value(),
                approval.marketId().marketCode(), approval.marketId().marketProductCode(),
                approval.observationObservedAt(), approval.integrationId().value(), approval.integrationCreatedAt(),
                approval.status(), approval.createdAt());
    }

    public IntegrationApproval toDomain(ApprovalSnapshot snapshot) {
        return new IntegrationApproval(new IntegrationAcceptanceId(snapshot.id()), new ObservationId(snapshot.observationId()),
                new ProductMarketId(snapshot.marketCode(), snapshot.marketProductCode()), snapshot.observationObservedAt(),
                new IntegrationId(snapshot.integrationId()), snapshot.integrationCreatedAt(), snapshot.status(),
                snapshot.createdAt());
    }
}
