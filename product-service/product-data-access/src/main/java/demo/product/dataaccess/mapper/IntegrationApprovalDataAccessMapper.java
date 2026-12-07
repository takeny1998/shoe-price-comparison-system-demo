package demo.product.dataaccess.mapper;

import demo.common.domain.valueobject.IntegrationApprovalStatus;
import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import demo.common.domain.valueobject.ProductId;
import demo.product.domain.entity.IntegrationApproval;
import demo.product.domain.valueobject.IntegrationAcceptanceId;
import java.time.Instant;
import lombok.Builder;

public final class IntegrationApprovalDataAccessMapper {
    public IntegrationApprovalSnapshot toSnapshot(final IntegrationApproval approval) {
        return IntegrationApprovalSnapshot.builder()
                .id(approval.id())
                .integrationId(approval.integrationId())
                .productId(approval.productId())
                .observationId(approval.observationId())
                .revision(approval.revision())
                .status(approval.status())
                .createdAt(approval.createdAt())
                .build();
    }

    public IntegrationApproval toDomain(final IntegrationApprovalSnapshot snapshot) {
        return IntegrationApproval.builder()
                .id(snapshot.id())
                .integrationId(snapshot.integrationId())
                .productId(snapshot.productId())
                .observationId(snapshot.observationId())
                .revision(snapshot.revision())
                .status(snapshot.status())
                .createdAt(snapshot.createdAt())
                .build();
    }

    @Builder
    public record IntegrationApprovalSnapshot(IntegrationAcceptanceId id, IntegrationId integrationId, ProductId productId,
                                       ObservationId observationId, long revision,
                                       IntegrationApprovalStatus status, Instant createdAt) {}
}
