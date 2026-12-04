package kr.system.reselling.shoes.service.catalog.domain.entity;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResolutionTest {

    @Test
    void conflictingArticleDecisionLeavesBindingAndAggregateUnchanged() {
        final Resolution resolution = article("DUNK LOW", null);
        resolution.initializeWithId(resolutionId());
        final ResolutionBinding first = binding("DUNK", entryId());
        final ResolutionBinding second = binding("LOW", entryId());
        first.initialize(resolution.getId());
        second.initialize(resolution.getId());
        first.updateStatus(ResolutionStatus.RESOLVED);
        resolution.addBindings(List.of(first, second));

        assertThatThrownBy(() -> resolution.decideBinding(second, ResolutionStatus.RESOLVED))
                .isInstanceOf(CatalogDomainException.class)
                .hasMessage("Article Resolution은 둘 이상의 CatalogEntry로 판정될 수 없습니다.");

        assertThat(first.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(second.getStatus()).isEqualTo(ResolutionStatus.PENDING);
        assertThat(resolution.getUpdatedBindingIds()).isEmpty();
        assertThat(((ResolutionVariant.Article) resolution.getVariant()).catalogEntryId())
                .isEqualTo(first.getCatalogEntryId());
    }

    @Test
    void replaceBindingOwnersUpdatesAllMatchingOwnersBeforeSynchronizingArticleOutcome() {
        final CatalogEntryId sourceId = entryId();
        final CatalogEntryId targetId = entryId();
        final ResolutionBinding first = binding("DUNK", sourceId);
        final ResolutionBinding second = binding("DUNK LOW", sourceId);
        final Resolution resolution = article("DUNK LOW", sourceId, first, second);
        resolution.initializeWithId(resolutionId());
        first.initialize(resolution.getId());
        second.initialize(resolution.getId());
        first.updateStatus(ResolutionStatus.RESOLVED);
        second.updateStatus(ResolutionStatus.RESOLVED);
        resolution.addBindings(List.of(first, second));
        final var firstId = first.getId();
        final var firstCatalogBindingId = first.getCatalogBindingId();

        resolution.replaceBindingOwners(
                List.of(first.getCatalogBindingId(), second.getCatalogBindingId()),
                targetId);

        assertThat(first.getCatalogEntryId()).isEqualTo(targetId);
        assertThat(first.getId()).isEqualTo(firstId);
        assertThat(first.getCatalogBindingId()).isEqualTo(firstCatalogBindingId);
        assertThat(first.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(second.getCatalogEntryId()).isEqualTo(targetId);
        assertThat(((ResolutionVariant.Article) resolution.getVariant()).catalogEntryId())
                .isEqualTo(targetId);
        assertThat(resolution.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(resolution.getUpdatedBindingIds())
                .containsExactly(first.getId(), second.getId());

        resolution.replaceBindingOwners(
                List.of(first.getCatalogBindingId(), second.getCatalogBindingId()),
                targetId);

        assertThat(resolution.getUpdatedBindingIds())
                .containsExactly(first.getId(), second.getId());
    }

    @Test
    void upsertBindingsMatchesIndividualArticleBindingTexts() {
        final Resolution resolution = article("NIKE DUNK LOW PRO", null);
        resolution.initializeWithId(resolutionId());
        final CatalogEntry nikeDunk = catalogArticle(
                BrandCode.NIKE,
                "DUNK LOW", "JORDAN");

        resolution.upsertBindings(List.of(nikeDunk));

        assertThat(resolution.getBindings())
                .singleElement()
                .satisfies(binding -> {
                    assertThat(binding.getCatalogEntryId())
                            .isEqualTo(nikeDunk.getId());
                    assertThat(binding.getBindingText())
                            .isEqualTo(text("DUNK LOW"));
                });
        assertThat(resolution.getAddedBindingIds())
                .containsExactly(resolution.getBindings().getFirst().getId());
    }

    @Test
    void upsertBindingsMatchesCompleteSizeTokensAndFractions() {
        final Resolution resolution = size(
                "UK 8.5 / EU 42½ / US 9 2/3",
                List.of());
        resolution.initializeWithId(resolutionId());
        final CatalogEntry ukSize = catalogSize("8.5");
        final CatalogEntry euSize = catalogSize("42½");
        final CatalogEntry wholeSize = catalogSize("9");
        final CatalogEntry partialSize = catalogSize("42");

        resolution.upsertBindings(
                List.of(
                        ukSize,
                        euSize,
                        wholeSize,
                        partialSize));

        assertThat(resolution.getBindings())
                .extracting(ResolutionBinding::getBindingText)
                .containsExactly(text("8.5"), text("42½"));
        assertThat(resolution.getAddedBindingIds())
                .containsExactlyElementsOf(resolution.getBindings().stream()
                        .map(ResolutionBinding::getId)
                        .toList());
    }

    @Test
    void upsertBindingsMaterializesAllArticleOwnersAsOneBatch() {
        final Resolution resolution = article("DUNK LOW", null);
        resolution.initializeWithId(resolutionId());
        final CatalogEntry dunkOwner = catalogArticle(
                BrandCode.NIKE,
                "DUNK");
        final CatalogEntry lowOwner = catalogArticle(
                BrandCode.NIKE,
                "LOW");

        resolution.upsertBindings(
                List.of(dunkOwner, lowOwner));

        assertThat(resolution.getBindings()).hasSize(2);
        assertThat(resolution.getBindings()).extracting(ResolutionBinding::getStatus)
                .containsExactly(ResolutionStatus.PENDING, ResolutionStatus.PENDING);
        assertThat(resolution.getAddedBindingIds()).hasSize(2);
        assertThat(resolution.getStatus()).isEqualTo(ResolutionStatus.PENDING);
        assertThat(((ResolutionVariant.Article) resolution.getVariant())
                .catalogEntryId()).isNull();
    }

    @Test
    void upsertBindingsPreservesSizeTokenBoundaryAndSkipsExistingCatalogBinding() {
        final Resolution sizeResolution = size("270", List.of());
        sizeResolution.initializeWithId(resolutionId());
        sizeResolution.upsertBindings(catalogSize("27"));
        assertThat(sizeResolution.getBindings()).isEmpty();
        assertThat(sizeResolution.getAddedBindingIds()).isEmpty();
        sizeResolution.upsertBindings(catalogSize("270"));
        assertThat(sizeResolution.getBindings()).hasSize(1);
        assertThat(sizeResolution.getAddedBindingIds())
                .containsExactly(sizeResolution.getBindings().getFirst().getId());

        final CatalogEntry candidate = catalogArticle(BrandCode.NIKE, "DUNK");
        final CatalogBinding catalogBinding = candidate.getBindings().getFirst();
        final Resolution articleResolution = article("DUNK LOW", null);
        articleResolution.initializeWithId(resolutionId());
        final ResolutionBinding existing = ResolutionBinding.builder()
                .catalogBindingId(catalogBinding.getId())
                .catalogEntryId(candidate.getId())
                .bindingText(catalogBinding.getBindingText())
                .build();
        existing.initialize(
                articleResolution.getId(),
                catalogBinding.getId(),
                candidate.getId());
        articleResolution.addBindings(List.of(existing));

        articleResolution.upsertBindings(candidate);

        assertThat(articleResolution.getBindings()).containsExactly(existing);
        assertThat(articleResolution.getAddedBindingIds()).isEmpty();
    }

    private static Resolution article(
            final String resolutionText,
            final CatalogEntryId outcome,
            final ResolutionBinding... bindings) {
        return Resolution.builder()
                .resolutionText(text(resolutionText))
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, outcome))
                .bindings(new ArrayList<>(List.of(bindings)))
                .build();
    }

    private static Resolution size(
            final String resolutionText,
            final List<CatalogEntryId> outcome) {
        return Resolution.builder()
                .resolutionText(text(resolutionText))
                .variant(new ResolutionVariant.Size(outcome))
                .bindings(new ArrayList<>())
                .build();
    }

    private static ResolutionBinding binding(
            final String bindingText,
            final CatalogEntryId ownerId) {
        return ResolutionBinding.builder()
                .catalogBindingId(new CatalogBindingId(UUID.randomUUID()))
                .catalogEntryId(ownerId)
                .bindingText(text(bindingText))
                .build();
    }

    private static CatalogEntry catalogArticle(
            final BrandCode brandCode,
            final String... bindingTexts) {
        final CatalogEntry entry = CatalogEntry.builder()
                .variant(new CatalogEntryVariant.Article(brandCode))
                .bindings(catalogBindings(bindingTexts))
                .build();
        entry.initialize();
        return entry;
    }

    private static CatalogEntry catalogSize(
            final String bindingText) {
        final CatalogEntry entry = CatalogEntry.builder()
                .variant(new CatalogEntryVariant.Size())
                .bindings(catalogBindings(bindingText))
                .build();
        entry.initialize();
        return entry;
    }

    private static List<CatalogBinding> catalogBindings(
            final String... bindingTexts) {
        final List<CatalogBinding> bindings = new ArrayList<>();
        for (final String bindingText : bindingTexts) {
            bindings.add(
                    CatalogBinding.builder()
                            .bindingText(text(bindingText))
                            .build());
        }
        return bindings;
    }

    private static BindingText text(final String value) {
        return new BindingText(value);
    }

    private static CatalogEntryId entryId() {
        return new CatalogEntryId(UUID.randomUUID());
    }

    private static ResolutionId resolutionId() {
        return new ResolutionId(UUID.randomUUID());
    }
}
