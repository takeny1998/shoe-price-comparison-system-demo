package demo.collection.dataaccess.approval.mapper;

import demo.collection.dataaccess.approval.entity.ReplacementApprovalEntity;
import demo.collection.domain.entity.ReplacementApproval;
import demo.common.domain.valueobject.CollectionId;
import demo.common.domain.valueobject.ReplacementId;

import org.springframework.stereotype.Component;

@Component
public final class ReplacementApprovalDataAccessMapper {
    public ReplacementApprovalEntity toEntity(final ReplacementApproval source) {
        return ReplacementApprovalEntity.builder()
                .id(source.id().value())
                .collectionId(source.collectionId().value())
                .revision(source.revision())
                .status(source.status())
                .createdAt(source.createdAt())
                .build();
    }

    public ReplacementApproval toDomain(final ReplacementApprovalEntity entity) {
        return ReplacementApproval.builder()
                .id(new ReplacementId(entity.id()))
                .collectionId(new CollectionId(entity.collectionId()))
                .revision(entity.revision())
                .status(entity.status())
                .createdAt(entity.createdAt())
                .build();
    }
}
