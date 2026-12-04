package kr.system.reselling.shoes.service.catalog.domain;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntryVariant;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.event.CatalogBindingsTransferredEvent;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogDomainServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-09-30T00:00:00Z");

    private final CatalogDomainServiceImpl service =
            new CatalogDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void registerArticleInitializesTargetAndUpsertsCanonicalRelation() {
        final CatalogEntry target = CatalogEntry.builder()
                .variant(new CatalogEntryVariant.Article(BrandCode.NIKE))
                .build();
        final List<CatalogBinding> bindings = incomingArticle("DUNK LOW").getBindings();
        final Resolution resolution = articleResolution("NIKE DUNK LOW PRO");

        final var event = service.registerEntry(
                target,
                bindings,
                new ArrayList<>(List.of(resolution)));

        assertThat(event.getCatalogEntry()).isSameAs(target);
        assertThat(event.getCreatedAt()).isEqualTo(NOW);
        assertThat(target.getId()).isNotNull();
        assertThat(target.getBindings()).singleElement()
                .satisfies(binding -> assertThat(binding.getId()).isNotNull());
        assertThat(resolution.getBindings()).singleElement().satisfies(binding -> {
            assertThat(binding.getCatalogBindingId())
                    .isEqualTo(target.getBindings().getFirst().getId());
            assertThat(binding.getCatalogEntryId())
                    .isEqualTo(target.getId());
            assertThat(binding.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        });
        assertThat(resolution.getAddedBindingIds())
                .containsExactly(resolution.getBindings().getFirst().getId());
    }

    @Test
    void registerSizeUpsertsMatchingPendingRelation() {
        final CatalogEntry target = CatalogEntry.builder()
                .variant(new CatalogEntryVariant.Size())
                .build();
        final List<CatalogBinding> bindings = incomingSize("270").getBindings();
        final Resolution resolution = sizeResolution("270");

        final var event = service.registerEntry(
                target,
                bindings,
                new ArrayList<>(List.of(resolution)));

        assertThat(event.getCatalogEntry()).isSameAs(target);
        assertThat(resolution.getBindings()).singleElement()
                .satisfies(binding -> assertThat(binding.getStatus())
                        .isEqualTo(ResolutionStatus.PENDING));
        assertThat(resolution.getAddedBindingIds())
                .containsExactly(resolution.getBindings().getFirst().getId());
    }

    @Test
    void registerExistingBindingTextLeavesDuplicateCandidateUninitialized() {
        final CatalogEntry target = catalogArticle("A-1");
        final CatalogBinding duplicateCandidate = incomingArticle("A-1")
                .getBindings().getFirst();

        final var event = service.registerEntry(
                target,
                List.of(duplicateCandidate),
                List.of());

        assertThat(event.getCatalogEntry()).isSameAs(target);
        assertThat(event.getAddedBindings()).isEmpty();
        assertThat(target.getBindings()).hasSize(1);
        assertThat(target.getBindings().getFirst().getBindingText())
                .isEqualTo(duplicateCandidate.getBindingText());
        assertThat(duplicateCandidate.getId()).isNull();
    }

    @Test
    void registerAddsOnlyNewBindingToExistingTarget() {
        final CatalogEntry target = catalogArticle("DD1391");
        final CatalogBinding existing = target.getBindings().getFirst();
        final CatalogEntry incoming = incomingArticle("DD1391", "DUNK");
        final CatalogBinding duplicateCandidate = incoming.getBindings().getFirst();
        final CatalogBinding added = incoming.getBindings().get(1);

        final var event = service.registerEntry(
                target,
                incoming.getBindings(),
                List.of());

        assertThat(event.getCatalogEntry()).isSameAs(target);
        assertThat(target.getBindings()).containsExactly(existing, added);
        assertThat(duplicateCandidate.getId()).isNull();
        assertThat(added.getId()).isNotNull();
        assertThat(event.getAddedBindings()).containsExactly(added);
    }

    @Test
    void transferPreservesBindingIdentityAndEmitsUpdatedEvent() {
        final CatalogBindingId catalogBindingId = bindingId();
        final CatalogEntry source = catalogArticle(catalogBindingId, "DUNK");
        final CatalogEntry target = catalogArticle();
        final Resolution resolution = articleResolution("NIKE DUNK LOW");
        final ResolutionBinding binding = relation(
                resolution,
                catalogBindingId,
                source.getId(),
                "DUNK",
                ResolutionStatus.RESOLVED);
        resolution.addBindings(List.of(binding));

        final CatalogBindingsTransferredEvent event = service.transferBindings(
                source,
                target,
                new ArrayList<>(List.of(resolution)));

        assertThat(source.getBindings()).isEmpty();
        assertThat(target.getBindings()).singleElement()
                .satisfies(moved -> assertThat(moved.getId()).isEqualTo(catalogBindingId));
        assertThat(binding.getCatalogEntryId()).isEqualTo(target.getId());
        assertThat(event.getChangedResolutionIds()).containsExactly(resolution.getId());
        assertThat(event.getCatalogEntry()).isSameAs(target);
        assertThat(event.getCreatedAt()).isEqualTo(NOW);
        assertThat(resolution.getUpdatedBindingIds()).containsExactly(binding.getId());
    }

    private static CatalogEntry incomingArticle(final String... bindings) {
        return incoming(new CatalogEntryVariant.Article(BrandCode.NIKE), bindings);
    }

    private static CatalogEntry incomingSize(final String... bindings) {
        return incoming(new CatalogEntryVariant.Size(), bindings);
    }

    private static CatalogEntry incoming(
            final CatalogEntryVariant variant,
            final String... bindingTexts) {
        final List<CatalogBinding> bindings = new ArrayList<>();
        for (final String bindingText : bindingTexts) {
            bindings.add(CatalogBinding.builder()
                    .bindingText(new BindingText(bindingText))
                    .build());
        }
        return CatalogEntry.builder()
                .variant(variant)
                .bindings(bindings)
                .build();
    }

    private static CatalogEntry catalogArticle(final String... bindingTexts) {
        return catalogArticle(new CatalogBindingId(UUID.randomUUID()), bindingTexts);
    }

    private static CatalogEntry catalogArticle(
            final CatalogBindingId catalogBindingId,
            final String... bindingTexts) {
        final List<CatalogBinding> bindings = new ArrayList<>();
        for (int index = 0; index < bindingTexts.length; index++) {
            bindings.add(CatalogBinding.builder()
                    .id(index == 0 ? catalogBindingId : bindingId())
                    .bindingText(new BindingText(bindingTexts[index]))
                    .build());
        }
        final CatalogEntry entry = CatalogEntry.builder()
                .id(entryId())
                .variant(new CatalogEntryVariant.Article(BrandCode.NIKE))
                .bindings(bindings)
                .build();
        return entry;
    }

    private static Resolution articleResolution(final String resolutionText) {
        final Resolution resolution = Resolution.builder()
                .resolutionText(new BindingText(resolutionText))
                .variant(new ResolutionVariant.Article(BrandCode.NIKE, null))
                .build();
        resolution.initializeWithId(new ResolutionId(UUID.randomUUID()));
        return resolution;
    }

    private static Resolution sizeResolution(final String resolutionText) {
        final Resolution resolution = Resolution.builder()
                .resolutionText(new BindingText(resolutionText))
                .variant(new ResolutionVariant.Size(List.of()))
                .build();
        resolution.initializeWithId(new ResolutionId(UUID.randomUUID()));
        return resolution;
    }

    private static ResolutionBinding relation(
            final Resolution resolution,
            final CatalogBindingId catalogBindingId,
            final CatalogEntryId ownerId,
            final String bindingText,
            final ResolutionStatus status) {
        final ResolutionBinding binding = ResolutionBinding.builder()
                .catalogBindingId(catalogBindingId)
                .catalogEntryId(ownerId)
                .bindingText(new BindingText(bindingText))
                .build();
        binding.initialize(resolution.getId());
        binding.updateStatus(status);
        return binding;
    }

    private static CatalogBindingId bindingId() {
        return new CatalogBindingId(UUID.randomUUID());
    }

    private static CatalogEntryId entryId() {
        return new CatalogEntryId(UUID.randomUUID());
    }
}
