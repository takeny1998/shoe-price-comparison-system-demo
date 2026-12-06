package demo.product.dataaccess.mapper;

import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.valueobject.IntegrationAcceptanceId;
import java.time.Instant;

public final class IntegrationApprovalDataAccessMapper {
    public IntegrationApprovalSnapshot toSnapshot(final IntegrationApproval approval) {
        return new IntegrationApprovalSnapshot(approval.id(), approval.integrationId(), approval.productId(),
                approval.observationId(), approval.revision(), approval.status(), approval.createdAt());
    }

    public IntegrationApproval toDomain(final IntegrationApprovalSnapshot snapshot) {
        return new IntegrationApproval(snapshot.id(), snapshot.integrationId(), snapshot.productId(), snapshot.observationId(),
                snapshot.revision(), snapshot.status(), snapshot.createdAt());
    }

    public record IntegrationApprovalSnapshot(IntegrationAcceptanceId id, IntegrationId integrationId, ProductId productId,
                                       ObservationId observationId, long revision,
                                       IntegrationApprovalStatus status, Instant createdAt) {}
}
