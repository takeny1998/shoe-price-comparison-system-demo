package kr.system.reselling.shoes.service.catalog.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.BaseEntity;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionBindingId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

@Getter
@SuperBuilder
public class ResolutionBinding extends BaseEntity<ResolutionBindingId> {

    private CatalogBindingId catalogBindingId;

    private CatalogEntryId catalogEntryId;

    private BindingText bindingText;

    private @Nullable ResolutionStatus status;

    public void initialize(final @NonNull ResolutionId resolutionId) {
        initialize(resolutionId, catalogBindingId, catalogEntryId);
    }

    public void initialize(
            final @NonNull ResolutionId resolutionId,
            final @NonNull CatalogBindingId catalogBindingId,
            final @NonNull CatalogEntryId catalogEntryId) {
        if (getId() != null) {
            throw new CatalogDomainException(
                    "이미 초기화된 ResolutionBinding입니다.");
        }

        if (resolutionId == null
                || catalogBindingId == null
                || catalogEntryId == null) {
            throw new CatalogDomainException(
                    "ResolutionBinding authority는 모두 필수입니다.");
        }

        this.catalogBindingId = catalogBindingId;
        this.catalogEntryId = catalogEntryId;
        setId(new ResolutionBindingId(
                resolutionId,
                catalogBindingId));
        status = ResolutionStatus.PENDING;
    }

    public void updateStatus(final @NonNull ResolutionStatus status) {
        this.status = status;
    }

    public void replaceOwner(final @NonNull CatalogEntryId catalogEntryId) {
        this.catalogEntryId = catalogEntryId;
    }
}
