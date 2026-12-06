package demo.product.dataaccess;

import demo.product.domain.valueobject.IntegrationAcceptanceId;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.product.domain.entity.IntegrationApproval;
import demo.common.domain.valueobject.IntegrationApprovalStatus;
import java.time.Instant;
import java.util.UUID;

record IntegrationApprovalSnapshot(IntegrationAcceptanceId id, IntegrationId integrationId, ProductId productId,
                                   ObservationId observationId, long revision,
                                   IntegrationApprovalStatus status, Instant createdAt) {
    static IntegrationApprovalSnapshot from(final IntegrationApproval approval) {
        return new IntegrationApprovalSnapshot(approval.id(), approval.integrationId(), approval.productId(),
                approval.observationId(), approval.revision(), approval.status(), approval.createdAt());
    }

    IntegrationApproval toDomain() {
        return new IntegrationApproval(id, integrationId, productId, observationId, revision, status, createdAt);
    }
}
