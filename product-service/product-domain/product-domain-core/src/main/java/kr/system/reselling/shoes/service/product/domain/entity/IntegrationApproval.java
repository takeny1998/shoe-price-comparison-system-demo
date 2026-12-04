package kr.system.reselling.shoes.service.product.domain.entity;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ProductMarketId;
import kr.system.reselling.shoes.service.product.domain.valueobject.IntegrationAcceptanceId;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.time.Instant;
import java.util.UUID;
import kr.system.reselling.shoes.service.product.domain.valueobject.IncomingIntegration;

@Getter
@SuperBuilder
public class IntegrationApproval extends AggregateRoot<IntegrationAcceptanceId> {

    private ObservationId observationId;

    private ProductMarketId marketId;

    private Instant observationObservedAt;

    private IntegrationId integrationId;

    private Instant integrationCreatedAt;

    private IntegrationApprovalStatus status;

    private Instant createdAt;

    public static @NonNull IntegrationApproval create(
            final @NonNull Product product,
            final @NonNull Observation observation,
            final @NonNull IncomingIntegration incomingIntegration,
            final @NonNull IntegrationApprovalStatus status,
            final @NonNull Instant createdAt) {
        return IntegrationApproval.builder()
                .id(new IntegrationAcceptanceId(UUID.randomUUID()))
                .observationId(observation.getId())
                .marketId(product.getMarketId())
                .observationObservedAt(observation.getObservedAt())
                .integrationId(incomingIntegration.integrationId())
                .integrationCreatedAt(incomingIntegration.integrationCreatedAt())
                .status(status)
                .createdAt(createdAt)
                .build();
    }

    public void updateStatus(final @NonNull IntegrationApprovalStatus status) {
        this.status = status;
    }
}
