package kr.system.reselling.shoes.service.catalog.domain.entity;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionBindingId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupStatus;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ResolutionGroupTest {

    @Test
    void addBindingsStoresIdentitySnapshotsAndSkipsDuplicateMembership() {
        final ResolutionGroup group = articleGroup();
        group.initialize();
        final ResolutionBinding first = relation("DUNK", entryId(), ResolutionStatus.PENDING);
        final ResolutionBinding duplicate = ResolutionBinding.builder()
                .id(first.getId())
                .catalogBindingId(new CatalogBindingId(UUID.randomUUID()))
                .catalogEntryId(entryId())
                .bindingText(new BindingText("DUNK"))
                .status(ResolutionStatus.RESOLVED)
                .build();

        group.addBindings(List.of(first, duplicate));

        assertThat(group.getBindings()).hasSize(1);
        assertThat(group.getBindings().getFirst().getId()).isEqualTo(first.getId());
        assertThat(group.getBindings().getFirst().getCatalogBindingId())
                .isEqualTo(first.getCatalogBindingId());
        assertThat(group.getBindings().getFirst().getCatalogEntryId())
                .isEqualTo(first.getCatalogEntryId());
        assertThat(group.getBindings().getFirst().getBindingText())
                .isEqualTo(first.getBindingText());
        assertThat(group.getBindings().getFirst().getStatus())
                .isEqualTo(first.getStatus());

        first.updateStatus(ResolutionStatus.UNRESOLVED);
        assertThat(group.getBindings().getFirst().getStatus()).isEqualTo(ResolutionStatus.PENDING);
    }

    @Test
    void activeOwnerCountControlsNormalAndConflictStatus() {
        final ResolutionGroup group = articleGroup();
        group.initialize();
        final ResolutionBinding first = relation(
                "DUNK", entryId(), ResolutionStatus.PENDING);
        final ResolutionBinding second = relation(
                "LOW", first.getCatalogEntryId(), ResolutionStatus.RESOLVED);
        final ResolutionBinding third = relation(
                "PRO", entryId(), ResolutionStatus.PENDING);

        group.addBindings(List.of(first, second));
        assertThat(group.getStatus()).isEqualTo(ResolutionGroupStatus.NORMAL);

        group.addBindings(List.of(third));
        assertThat(group.getStatus()).isEqualTo(ResolutionGroupStatus.CONFLICT);

    }

    private static ResolutionGroup articleGroup() {
        return ResolutionGroup.builder()
                .variant(new ResolutionGroupVariant.Article(BrandCode.NIKE))
                .build();
    }

    private static ResolutionBinding relation(
            final String bindingText,
            final CatalogEntryId ownerId,
            final ResolutionStatus status) {
        final CatalogBindingId catalogBindingId = new CatalogBindingId(UUID.randomUUID());
        final ResolutionId resolutionId = new ResolutionId(UUID.randomUUID());
        return ResolutionBinding.builder()
                .id(new ResolutionBindingId(resolutionId, catalogBindingId))
                .catalogBindingId(catalogBindingId)
                .catalogEntryId(ownerId)
                .bindingText(new BindingText(bindingText))
                .status(status)
                .build();
    }

    private static CatalogEntryId entryId() {
        return new CatalogEntryId(UUID.randomUUID());
    }
}
