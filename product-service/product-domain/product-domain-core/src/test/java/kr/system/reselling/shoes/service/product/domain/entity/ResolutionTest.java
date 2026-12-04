package kr.system.reselling.shoes.service.product.domain.entity;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.service.product.domain.exception.ProductDomainException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResolutionTest {

    @Test
    void appliesCatalogProjectionAndSkipsTheSameProjection() {
        final Resolution resolution = article("DUNK LOW");
        resolution.initialize();
        final CatalogEntryId firstTarget = entryId();
        assertThat(resolution.applyCatalogProjection(
                ResolutionStatus.RESOLVED,
                new ResolutionVariant.Article(BrandCode.NIKE, firstTarget),
                3L,
                0L,
                3L,
                0L).changed()).isTrue();
        assertThat(resolution.applyCatalogProjection(
                ResolutionStatus.RESOLVED,
                new ResolutionVariant.Article(BrandCode.NIKE, firstTarget),
                3L,
                0L,
                3L,
                0L).changed()).isFalse();
        assertThat(resolution.applyCatalogProjection(
                ResolutionStatus.RESOLVED,
                new ResolutionVariant.Article(BrandCode.NIKE, firstTarget),
                4L,
                0L,
                4L,
                0L).changed()).isTrue();

        assertThat(resolution.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(resolution.getCandidateCount()).isEqualTo(4L);
        assertThat(resolution.getResolvedCount()).isEqualTo(4L);
        assertThat(((ResolutionVariant.Article) resolution.getVariant()).catalogEntryId())
                .isEqualTo(firstTarget);
    }

    @Test
    void rejectsCatalogStateWithDifferentArticleBrand() {
        final Resolution resolution = article("DUNK LOW");
        resolution.initialize();

        assertThatThrownBy(() -> resolution.applyCatalogProjection(
                ResolutionStatus.RESOLVED,
                new ResolutionVariant.Article(BrandCode.ADIDAS, entryId()),
                1L,
                0L,
                1L,
                0L)).isInstanceOf(ProductDomainException.class);
    }

    @Test
    void rejectsCatalogStateThatChangesResolutionKind() {
        final Resolution resolution = article("DUNK LOW");
        resolution.initialize();

        assertThatThrownBy(() -> resolution.applyCatalogProjection(
                ResolutionStatus.RESOLVED,
                new ResolutionVariant.Size(java.util.List.of(entryId())),
                1L,
                0L,
                1L,
                0L)).isInstanceOf(ProductDomainException.class);
    }

    private static Resolution article(final String text) {
        return Resolution.builder()
                .resolutionText(new BindingText(text))
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, null))
                .build();
    }

    private static CatalogEntryId entryId() {
        return new CatalogEntryId(UUID.randomUUID());
    }
}
