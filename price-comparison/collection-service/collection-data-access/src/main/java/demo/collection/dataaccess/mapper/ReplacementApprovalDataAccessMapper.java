package demo.collection.dataaccess.mapper;

import demo.collection.dataaccess.entity.ReplacementApprovalEntity;
import demo.collection.domain.entity.ReplacementApproval;

public final class ReplacementApprovalDataAccessMapper {
    public ReplacementApprovalEntity toEntity(final ReplacementApproval approval) {
        return ReplacementApprovalEntity.builder()
                .id(approval.id())
                .collectionId(approval.collectionId())
                .revision(approval.revision())
                .status(approval.status())
                .createdAt(approval.createdAt())
                .build();
    }

    public ReplacementApproval toDomain(final ReplacementApprovalEntity entity) {
        return ReplacementApproval.builder()
                .id(entity.id())
                .collectionId(entity.collectionId())
                .revision(entity.revision())
                .status(entity.status())
                .createdAt(entity.createdAt())
                .build();
    }
}
