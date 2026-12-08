package demo.product.dataaccess.mapper;

import demo.product.dataaccess.entity.IntegrationApprovalEntity;
import demo.product.domain.entity.IntegrationApproval;

public final class IntegrationApprovalDataAccessMapper {
    public IntegrationApprovalEntity toEntity(final IntegrationApproval approval) {
        return IntegrationApprovalEntity.builder()
                .id(approval.id())
                .integrationId(approval.integrationId())
                .productId(approval.productId())
                .observationId(approval.observationId())
                .revision(approval.revision())
                .status(approval.status())
                .createdAt(approval.createdAt())
                .build();
    }

    public IntegrationApproval toDomain(final IntegrationApprovalEntity entity) {
        return IntegrationApproval.builder()
                .id(entity.id())
                .integrationId(entity.integrationId())
                .productId(entity.productId())
                .observationId(entity.observationId())
                .revision(entity.revision())
                .status(entity.status())
                .createdAt(entity.createdAt())
                .build();
    }
}
