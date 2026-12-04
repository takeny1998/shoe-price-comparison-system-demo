package kr.system.reselling.shoes.service.catalog.domain.entity;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ResolutionVariantTest {

    @Test
    void articleAutomaticallyResolvesPendingBindingsForOneActiveOwner() {
        final CatalogEntryId owner = entryId();
        final ResolutionBinding first = binding(owner, ResolutionStatus.PENDING);
        final ResolutionBinding second = binding(owner, ResolutionStatus.PENDING);
        final ResolutionVariant.Article article = new ResolutionVariant.Article(BrandCode.NIKE, null);

        assertThat(article.calculateStatus(List.of(first, second)))
                .isEqualTo(ResolutionStatus.RESOLVED);

        assertThat(first.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(second.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(article.catalogEntryId()).isEqualTo(owner);
    }

    @Test
    void articleWithOnlyUnresolvedBindingsClearsOutcomeAndIsUnresolved() {
        final ResolutionVariant.Article article =
                new ResolutionVariant.Article(BrandCode.NIKE, entryId());

        assertThat(article.calculateStatus(List.of(
                binding(entryId(), ResolutionStatus.UNRESOLVED))))
                .isEqualTo(ResolutionStatus.UNRESOLVED);
        assertThat(article.catalogEntryId()).isNull();
    }

    @Test
    void sizeKeepsMultipleDistinctResolvedTargetsInBindingOrder() {
        final CatalogEntryId first = entryId();
        final CatalogEntryId second = entryId();
        final ResolutionVariant.Size size = new ResolutionVariant.Size(List.of());

        assertThat(size.calculateStatus(List.of(
                binding(first, ResolutionStatus.RESOLVED),
                binding(second, ResolutionStatus.RESOLVED))))
                .isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(size.catalogEntryIds()).containsExactly(first, second);
    }

    @Test
    void sizeDeduplicatesRepeatedResolvedTarget() {
        final CatalogEntryId target = entryId();
        final ResolutionVariant.Size size = new ResolutionVariant.Size(List.of());

        assertThat(size.calculateStatus(List.of(
                binding(target, ResolutionStatus.RESOLVED),
                binding(target, ResolutionStatus.RESOLVED))))
                .isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(size.catalogEntryIds()).containsExactly(target);
    }

    @Test
    void sizeResolvedAndPendingBindingsExposeResolvedTargetsButStayPending() {
        final CatalogEntryId resolvedTarget = entryId();
        final ResolutionVariant.Size size = new ResolutionVariant.Size(List.of());

        assertThat(size.calculateStatus(List.of(
                binding(resolvedTarget, ResolutionStatus.RESOLVED),
                binding(entryId(), ResolutionStatus.PENDING))))
                .isEqualTo(ResolutionStatus.PENDING);
        assertThat(size.catalogEntryIds()).containsExactly(resolvedTarget);
    }

    @Test
    void sizeWithOnlyUnresolvedBindingsClearsTargetsAndIsUnresolved() {
        final ResolutionVariant.Size size = new ResolutionVariant.Size(List.of(entryId()));

        assertThat(size.calculateStatus(List.of(
                binding(entryId(), ResolutionStatus.UNRESOLVED),
                binding(entryId(), ResolutionStatus.UNRESOLVED))))
                .isEqualTo(ResolutionStatus.UNRESOLVED);
        assertThat(size.catalogEntryIds()).isEmpty();
    }

    @Test
    void sizeExcludesUnresolvedBindingsWhenResolvedTargetsExist() {
        final CatalogEntryId target = entryId();
        final ResolutionVariant.Size size = new ResolutionVariant.Size(List.of());

        assertThat(size.calculateStatus(List.of(
                binding(target, ResolutionStatus.RESOLVED),
                binding(entryId(), ResolutionStatus.UNRESOLVED))))
                .isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(size.catalogEntryIds()).containsExactly(target);
    }

    private static ResolutionBinding binding(
            final CatalogEntryId owner,
            final ResolutionStatus status) {
        return ResolutionBinding.builder()
                .catalogBindingId(new CatalogBindingId(UUID.randomUUID()))
                .catalogEntryId(owner)
                .bindingText(new BindingText("text"))
                .status(status)
                .build();
    }

    private static CatalogEntryId entryId() {
        return new CatalogEntryId(UUID.randomUUID());
    }
}
