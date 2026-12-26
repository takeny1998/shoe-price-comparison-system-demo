package demo.product.dataaccess.entity;

import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.product.domain.valueobject.IntegrationAcceptanceId;
import java.time.Instant;
import lombok.Builder;

@Builder
public record IntegrationApprovalEntity(
        IntegrationAcceptanceId id,
        IntegrationId integrationId,
        ProductId productId,
        ObservationId observationId,
        long revision,
        IntegrationApprovalStatus status,
        Instant createdAt) {}
