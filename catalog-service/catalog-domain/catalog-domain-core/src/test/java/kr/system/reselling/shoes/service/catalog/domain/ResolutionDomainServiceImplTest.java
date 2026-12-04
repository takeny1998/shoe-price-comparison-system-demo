package kr.system.reselling.shoes.service.catalog.domain;

import kr.system.reselling.shoes.domain.valueobject.BrandCode;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroup;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroupVariant;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.event.ResolutionBindingDecidedEvent;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogNotFoundException;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionBindingId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupStatus;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ResolutionDomainServiceImplTest {

    private static final Instant NOW = Instant.parse("2026-09-30T00:00:00Z");
    private static final BrandCode BRAND = BrandCode.NIKE;

    private final ResolutionDomainServiceImpl service =
            new ResolutionDomainServiceImpl(Clock.fixed(NOW, ZoneOffset.UTC));

    @Test
    void decisionEmitsUpdatedEventContainingTheDecidedBinding() {
        final Resolution resolution = resolution(uuid(1), articleVariant());
        final ResolutionBinding target = relation(1, 11, 101, ResolutionStatus.RESOLVED);
        final ResolutionBinding other = relation(1, 12, 102, ResolutionStatus.RESOLVED);
        other.replaceOwner(target.getCatalogEntryId());
        resolution.addBindings(List.of(target, other));

        final ResolutionBindingDecidedEvent event = service.decideBinding(
                resolution,
                target,
                ResolutionStatus.UNRESOLVED);

        assertThat(event.getResolution()).isSameAs(resolution);
        assertThat(event.getCreatedAt()).isEqualTo(NOW);
        assertThat(target.getStatus()).isEqualTo(ResolutionStatus.UNRESOLVED);
        assertThat(other.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(resolution.getUpdatedBindingIds()).containsExactly(target.getId());

        final Resolution single = resolution(uuid(2), articleVariant());
        final ResolutionBinding only = relation(2, 21, 201, ResolutionStatus.RESOLVED);
        single.addBindings(List.of(only));

        service.decideBinding(single, only, ResolutionStatus.UNRESOLVED);

        assertThat(only.getStatus()).isEqualTo(ResolutionStatus.UNRESOLVED);
        assertThat(single.getStatus()).isEqualTo(ResolutionStatus.UNRESOLVED);
        assertThat(((ResolutionVariant.Article) single.getVariant()).catalogEntryId()).isNull();
        assertThat(single.getBindings()).containsExactly(only);
        assertThat(single.getUpdatedBindingIds()).containsExactly(only.getId());
    }

    @Test
    void missingCompositeBindingIdFailsWithoutChangingBindingStatus() {
        final Resolution resolution = resolution(uuid(1), articleVariant());
        final ResolutionBinding binding = relation(1, 11, 101, ResolutionStatus.RESOLVED);
        resolution.addBindings(List.of(binding));
        final ResolutionBindingId missingBindingId = new ResolutionBindingId(
                new ResolutionId(uuid(1)),
                catalogBinding(12));

        assertThatThrownBy(() -> resolution.findBindingOrThrow(missingBindingId))
                .isInstanceOf(CatalogNotFoundException.class);

        assertThat(binding.getStatus()).isEqualTo(ResolutionStatus.RESOLVED);
        assertThat(resolution.getUpdatedBindingIds()).isEmpty();
    }

    @Test
    void rebuildsGroupsFromPendingAndResolvedBindingsOnly() {
        final ResolutionBinding pending = relation(1, 11, 101, ResolutionStatus.PENDING);
        final ResolutionBinding resolved = relation(1, 12, 102, ResolutionStatus.RESOLVED);
        final ResolutionBinding unresolved = relation(1, 13, 103, ResolutionStatus.UNRESOLVED);
        final List<ResolutionGroup> groups = service.rebuildGroups(
                List.of(),
                List.of(resolution(uuid(1), articleVariant(), pending, resolved, unresolved)));

        assertThat(groups).singleElement().satisfies(group -> {
            assertThat(group.getVariant())
                    .isEqualTo(new ResolutionGroupVariant.Article(BRAND));
            assertThat(group.getBindings()).extracting(ResolutionBinding::getId)
                    .containsExactly(pending.getId(), resolved.getId());
            assertThat(group.getStatus()).isEqualTo(ResolutionGroupStatus.CONFLICT);
        });

        final List<ResolutionGroup> oneActiveGroup = service.rebuildGroups(
                List.of(), List.of(resolution(uuid(1), articleVariant(), pending, unresolved)));
        assertThat(oneActiveGroup).singleElement().satisfies(group -> {
            assertThat(group.getBindings()).extracting(ResolutionBinding::getId)
                    .containsExactly(pending.getId());
            assertThat(group.getBindings()).extracting(ResolutionBinding::getStatus)
                    .containsExactly(ResolutionStatus.PENDING);
            assertThat(group.getStatus()).isEqualTo(ResolutionGroupStatus.NORMAL);
        });
    }

    @Test
    void sameResolutionIdConnectsBindings() {
        final ResolutionBinding first = relation(1, 11, 101, ResolutionStatus.PENDING);
        final ResolutionBinding second = relation(1, 12, 102, ResolutionStatus.RESOLVED);

        assertThat(rebuild(first, second)).singleElement()
                .satisfies(group -> assertThat(group.getBindings())
                        .extracting(ResolutionBinding::getId)
                        .containsExactlyInAnyOrder(first.getId(), second.getId()));
    }

    @Test
    void sameCatalogBindingIdConnectsDifferentResolutions() {
        final CatalogBindingId shared = catalogBinding(99);
        final ResolutionBinding first = relation(1, shared, 101, ResolutionStatus.PENDING);
        final ResolutionBinding second = relation(2, shared, 102, ResolutionStatus.RESOLVED);

        assertThat(rebuild(first, second)).singleElement()
                .satisfies(group -> assertThat(group.getBindings())
                        .extracting(ResolutionBinding::getId)
                        .containsExactlyInAnyOrder(first.getId(), second.getId()));
    }

    @Test
    void sameCatalogEntryIdDoesNotConnectBindings() {
        final CatalogEntryId sharedOwner = new CatalogEntryId(uuid(900));
        final ResolutionBinding first = relation(
                1,
                catalogBinding(11),
                901,
                ResolutionStatus.PENDING);
        final ResolutionBinding second = relation(
                2,
                catalogBinding(12),
                902,
                ResolutionStatus.RESOLVED);
        first.replaceOwner(sharedOwner);
        second.replaceOwner(sharedOwner);

        assertThat(rebuild(first, second))
                .allSatisfy(group -> assertThat(group.getBindings()).hasSize(1))
                .extracting(group -> group.getBindings().getFirst().getId())
                .containsExactlyInAnyOrder(first.getId(), second.getId());
    }

    @Test
    void keepsIndirectConnectionsAcrossResolutionAndCatalogBindingEdges() {
        final ResolutionBinding first = relation(1, 11, 101, ResolutionStatus.PENDING);
        final ResolutionBinding second = relation(1, 12, 102, ResolutionStatus.PENDING);
        final ResolutionBinding third = relation(2, 12, 103, ResolutionStatus.RESOLVED);
        final ResolutionBinding fourth = relation(2, 13, 104, ResolutionStatus.PENDING);
        final ResolutionBinding fifth = relation(3, 13, 105, ResolutionStatus.RESOLVED);

        assertThat(rebuild(first, second, third, fourth, fifth)).singleElement()
                .satisfies(group -> assertThat(group.getBindings())
                        .extracting(ResolutionBinding::getId)
                        .containsExactlyInAnyOrder(first.getId(), second.getId(), third.getId(),
                                fourth.getId(), fifth.getId()));
    }

    @Test
    void splitRetainsExistingIdAndAssignsAnotherStableIdToRemainingGroup() {
        final ResolutionBinding first = relation(1, 11, 101, ResolutionStatus.PENDING);
        final ResolutionBinding splitEdge = relation(1, 12, 102, ResolutionStatus.PENDING);
        final ResolutionBinding third = relation(2, 12, 103, ResolutionStatus.RESOLVED);
        final ResolutionBinding fourth = relation(2, 13, 104, ResolutionStatus.PENDING);
        final List<Resolution> resolutions = List.of(
                resolution(uuid(1), articleVariant(), first, splitEdge),
                resolution(uuid(2), articleVariant(), third, fourth));
        final ResolutionGroup existing = service.rebuildGroups(List.of(), resolutions).getFirst();
        splitEdge.updateStatus(ResolutionStatus.UNRESOLVED);

        final List<ResolutionGroup> groups = service.rebuildGroups(List.of(existing), resolutions);
        final List<ResolutionGroup> retried = service.rebuildGroups(List.of(existing), resolutions);
        final List<ResolutionGroup> rebuiltAgain = service.rebuildGroups(groups, resolutions);

        assertThat(groups).hasSize(2);
        assertThat(groups).extracting(ResolutionGroup::getId).contains(existing.getId()).doesNotHaveDuplicates();
        assertThat(groups).filteredOn(group -> group.getId().equals(existing.getId()))
                .singleElement()
                .satisfies(group -> assertThat(group.getBindings())
                        .extracting(ResolutionBinding::getId)
                        .containsExactly(third.getId(), fourth.getId()));
        assertThat(groups).allSatisfy(group -> assertThat(group.getBindings())
                .noneMatch(binding -> binding.getStatus() == ResolutionStatus.UNRESOLVED));
        assertThat(retried).extracting(ResolutionGroup::getId)
                .containsExactlyElementsOf(groups.stream().map(ResolutionGroup::getId).toList());
        assertThat(rebuiltAgain).extracting(ResolutionGroup::getId)
                .containsExactlyElementsOf(groups.stream().map(ResolutionGroup::getId).toList());
    }

    @Test
    void reactivatedBindingRejoinsSplitComponents() {
        final ResolutionBinding first = relation(1, 11, 101, ResolutionStatus.PENDING);
        final ResolutionBinding edge = relation(1, 12, 102, ResolutionStatus.UNRESOLVED);
        final ResolutionBinding third = relation(2, 12, 103, ResolutionStatus.RESOLVED);
        final ResolutionBinding fourth = relation(2, 13, 104, ResolutionStatus.PENDING);
        final ResolutionGroupId retainedId = new ResolutionGroupId(uuid(500));
        final List<ResolutionGroup> splitGroups = List.of(
                group(new ResolutionGroupId(uuid(501)), first),
                group(retainedId, third, fourth));
        edge.updateStatus(ResolutionStatus.RESOLVED);

        final List<ResolutionGroup> groups = service.rebuildGroups(
                splitGroups,
                List.of(
                        resolution(uuid(1), articleVariant(), first, edge),
                        resolution(uuid(2), articleVariant(), third, fourth)));

        assertThat(groups).singleElement().satisfies(group -> {
            assertThat(group.getId()).isEqualTo(retainedId);
            assertThat(group.getBindings()).extracting(ResolutionBinding::getId)
                    .containsExactly(first.getId(), edge.getId(), third.getId(), fourth.getId());
        });
    }

    @Test
    void reusesExistingGroupIdForItsComponent() {
        final ResolutionBinding first = relation(1, 11, 101, ResolutionStatus.PENDING);
        final ResolutionBinding second = relation(1, 12, 102, ResolutionStatus.RESOLVED);
        final ResolutionGroupId existingId = new ResolutionGroupId(uuid(700));

        final List<ResolutionGroup> groups = service.rebuildGroups(
                List.of(group(existingId, first, second)),
                List.of(resolution(uuid(1), articleVariant(), first, second)));

        assertThat(groups).singleElement()
                .extracting(ResolutionGroup::getId)
                .isEqualTo(existingId);
    }

    @Test
    void returnsNoGroupsWhenNoActiveBindingsRemain() {
        final ResolutionBinding unresolved = relation(1, 11, 101, ResolutionStatus.UNRESOLVED);

        assertThat(service.rebuildGroups(
                List.of(group(new ResolutionGroupId(uuid(700)), unresolved)),
                List.of(resolution(uuid(1), articleVariant(), unresolved))))
                .isEmpty();
    }

    @Test
    void generatesStableIdsForSameInputWithoutExistingGroups() {
        final ResolutionBinding first = relation(1, 11, 101, ResolutionStatus.PENDING);
        final ResolutionBinding second = relation(2, 12, 102, ResolutionStatus.RESOLVED);
        final List<Resolution> input = List.of(
                resolution(uuid(1), articleVariant(), first),
                resolution(uuid(2), articleVariant(), second));

        final List<ResolutionGroup> firstResult = service.rebuildGroups(List.of(), input);
        final List<ResolutionGroup> secondResult = service.rebuildGroups(
                List.of(),
                List.of(input.getLast(), input.getFirst()));

        assertThat(firstResult).hasSize(2);
        assertThat(firstResult).extracting(ResolutionGroup::getId).doesNotHaveDuplicates();
        assertThat(secondResult).extracting(ResolutionGroup::getId)
                .containsExactlyElementsOf(firstResult.stream()
                        .map(ResolutionGroup::getId)
                        .toList());
    }

    @Test
    void derivesSizeGroupVariantFromItsResolution() {
        final ResolutionBinding binding = relation(1, 11, 101, ResolutionStatus.PENDING);
        final Resolution size = resolution(
                uuid(1),
                new ResolutionVariant.Size(List.of()),
                binding);

        assertThat(service.rebuildGroups(List.of(), List.of(size)))
                .singleElement()
                .extracting(ResolutionGroup::getVariant)
                .isEqualTo(new ResolutionGroupVariant.Size());
    }

    private List<ResolutionGroup> rebuild(final ResolutionBinding... bindings) {
        final Map<ResolutionId, List<ResolutionBinding>> bindingsByResolution =
                new LinkedHashMap<>();
        for (final ResolutionBinding binding : bindings) {
            final ResolutionId resolutionId = binding.getId().getValue().resolutionId();
            bindingsByResolution.computeIfAbsent(resolutionId, ignored -> new ArrayList<>())
                    .add(binding);
        }
        final List<Resolution> resolutions = bindingsByResolution.entrySet().stream()
                .map(entry -> resolution(
                        entry.getKey().getValue(),
                        articleVariant(),
                        entry.getValue().toArray(ResolutionBinding[]::new)))
                .toList();
        return service.rebuildGroups(List.of(), resolutions);
    }

    private static Resolution resolution(
            final UUID id,
            final ResolutionVariant variant,
            final ResolutionBinding... bindings) {
        return Resolution.builder()
                .id(new ResolutionId(id))
                .variant(variant)
                .bindings(new ArrayList<>(List.of(bindings)))
                .build();
    }

    private static ResolutionVariant.Article articleVariant() {
        return new ResolutionVariant.Article(BRAND, null);
    }

    private static ResolutionBinding relation(
            final long resolution,
            final long catalogBinding,
            final long catalogEntry,
            final ResolutionStatus status) {
        return relation(
                resolution,
                catalogBinding(catalogBinding),
                catalogEntry,
                status);
    }

    private static ResolutionBinding relation(
            final long resolution,
            final CatalogBindingId catalogBindingId,
            final long catalogEntry,
            final ResolutionStatus status) {
        return ResolutionBinding.builder()
                .id(new ResolutionBindingId(new ResolutionId(uuid(resolution)), catalogBindingId))
                .catalogBindingId(catalogBindingId)
                .catalogEntryId(new CatalogEntryId(uuid(catalogEntry)))
                .bindingText(new BindingText("BINDING-" + catalogEntry))
                .status(status)
                .build();
    }

    private static ResolutionGroup group(
            final ResolutionGroupId id,
            final ResolutionBinding... bindings) {
        final ResolutionGroup group = ResolutionGroup.builder()
                .id(id)
                .variant(new ResolutionGroupVariant.Article(BRAND))
                .build();
        group.addBindings(List.of(bindings));
        return group;
    }

    private static CatalogBindingId catalogBinding(final long value) {
        return new CatalogBindingId(uuid(value));
    }

    private static UUID uuid(final long value) {
        return new UUID(0, value);
    }
}
