package demo.product.domain.entity;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductMarketId;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.product.domain.valueobject.IntegrationAcceptanceId;

import java.time.Instant;
import java.util.UUID;

public record IntegrationApproval(IntegrationAcceptanceId id, ObservationId observationId, ProductMarketId marketId,
                                  Instant observationObservedAt, IntegrationId integrationId,
                                  Instant integrationCreatedAt, IntegrationApprovalStatus status, Instant createdAt) {
    public static IntegrationApproval create(ObservationId observationId, ProductMarketId marketId,
                                             Instant observationObservedAt, IntegrationId integrationId,
                                             Instant integrationCreatedAt, IntegrationApprovalStatus status, Instant createdAt) {
        return new IntegrationApproval(new IntegrationAcceptanceId(UUID.randomUUID()), observationId, marketId,
                observationObservedAt, integrationId, integrationCreatedAt, status, createdAt);
    }
}
