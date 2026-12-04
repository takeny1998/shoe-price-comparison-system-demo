package kr.system.reselling.shoes.service.catalog.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroup;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionGroupVariant;
import kr.system.reselling.shoes.service.catalog.domain.entity.ResolutionVariant;
import kr.system.reselling.shoes.service.catalog.domain.event.ResolutionBindingDecidedEvent;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionBindingId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ResolutionDomainServiceImpl implements ResolutionDomainService {

    private final Clock clock;

    public ResolutionDomainServiceImpl(final @NonNull Clock clock) {
        this.clock = clock;
    }

    @Override
    public @NonNull ResolutionBindingDecidedEvent decideBinding(
            final @NonNull Resolution resolution,
            final @NonNull ResolutionBinding binding,
            final @NonNull ResolutionStatus status) {
        resolution.decideBinding(binding, status);

        return ResolutionBindingDecidedEvent.builder()
                .resolution(resolution)
                .createdAt(clock.instant())
                .build();
    }

    @Override
    public @NonNull List<ResolutionGroup> rebuildGroups(
            final @NonNull List<ResolutionGroup> existingGroups,
            final @NonNull List<Resolution> currentResolutions) {

        final List<ResolutionBinding> activeBindings = currentResolutions.stream()
                .flatMap(resolution -> resolution.getBindings().stream())
                .filter(binding -> binding.getStatus() != ResolutionStatus.UNRESOLVED)
                .sorted(Comparator
                        .comparing((ResolutionBinding binding) ->
                                binding.getId().getValue().resolutionId().getValue())
                        .thenComparing(binding -> binding.getCatalogBindingId().getValue()))
                .toList();

        if (activeBindings.isEmpty()) {
            return List.of();
        }

        final int[] parent = new int[activeBindings.size()];
        for (int index = 0; index < parent.length; index++) {
            parent[index] = index;
            final ResolutionBinding binding = activeBindings.get(index);
            for (int peer = 0; peer < index; peer++) {
                final ResolutionBinding candidate = activeBindings.get(peer);
                if (binding.getId().getValue().resolutionId().equals(candidate.getId().getValue().resolutionId())
                        || binding.getCatalogBindingId().equals(candidate.getCatalogBindingId())) {
                    union(parent, index, peer);
                }
            }
        }

        final Map<Integer, List<ResolutionBinding>> componentsByRoot = new HashMap<>();
        for (int index = 0; index < activeBindings.size(); index++) {
            componentsByRoot.computeIfAbsent(
                    findRoot(parent, index),
                    ignored -> new ArrayList<>())
                    .add(activeBindings.get(index));
        }

        final List<List<ResolutionBinding>> components = componentsByRoot.values().stream()
                .sorted((left, right) -> compareBindingIds(
                        minimumBindingId(left),
                        minimumBindingId(right)))
                .toList();
        final List<ResolutionGroupVariant> componentVariants = components.stream()
                .map(component -> componentVariant(component, currentResolutions))
                .toList();

        final List<IdCandidate> candidates = new ArrayList<>();
        for (final ResolutionGroup existingGroup : existingGroups) {
            final List<ResolutionBinding> existingBindings = existingGroup.getBindings();
            for (int componentIndex = 0; componentIndex < components.size(); componentIndex++) {
                final long overlap = components.get(componentIndex).stream()
                        .map(ResolutionBinding::getId)
                        .distinct()
                        .filter(id -> existingBindings.stream().anyMatch(binding -> binding.getId().equals(id)))
                        .count();
                if (overlap > 0) {
                    candidates.add(new IdCandidate(
                            existingGroup.getId(),
                            componentIndex,
                            overlap,
                            minimumBindingId(components.get(componentIndex))));
                }
            }
        }
        candidates.sort(Comparator
                .comparingLong(IdCandidate::overlap).reversed()
                .thenComparing(candidate -> candidate.groupId().getValue())
                .thenComparing(IdCandidate::minimumBindingId, this::compareBindingIds));

        final Map<Integer, ResolutionGroupId> assignedIds = new HashMap<>();
        for (final IdCandidate candidate : candidates) {
            if (assignedIds.containsKey(candidate.componentIndex())
                    || assignedIds.containsValue(candidate.groupId())) {
                continue;
            }
            assignedIds.put(candidate.componentIndex(), candidate.groupId());
        }

        for (int componentIndex = 0; componentIndex < components.size(); componentIndex++) {
            if (assignedIds.containsKey(componentIndex)) {
                continue;
            }
            int collisionIndex = 0;
            ResolutionGroupId generatedId;
            do {
                generatedId = deterministicGroupId(
                        components.get(componentIndex),
                        componentVariants.get(componentIndex),
                        collisionIndex++);
            } while (assignedIds.containsValue(generatedId));
            assignedIds.put(componentIndex, generatedId);
        }

        final List<ResolutionGroup> rebuiltGroups = new ArrayList<>();
        for (int componentIndex = 0; componentIndex < components.size(); componentIndex++) {
            rebuiltGroups.add(ResolutionGroup.rebuild(
                    assignedIds.get(componentIndex), componentVariants.get(componentIndex),
                    components.get(componentIndex)));
        }
        return rebuiltGroups.stream()
                .sorted(Comparator.comparing(group -> group.getId().getValue()))
                .toList();
    }

    private @NonNull ResolutionGroupVariant toGroupVariant(
            final @NonNull ResolutionVariant variant) {

        return switch (variant) {
            case ResolutionVariant.Article article ->
                    new ResolutionGroupVariant.Article(
                            article.brandCode());
            case ResolutionVariant.Size ignored ->
                    new ResolutionGroupVariant.Size();
        };
    }

    private @NonNull ResolutionGroupVariant componentVariant(
            final @NonNull List<ResolutionBinding> component,
            final @NonNull List<Resolution> resolutions) {
        final ResolutionId firstResolutionId = component.getFirst().getId().getValue().resolutionId();
        return toGroupVariant(
                resolutions.stream().filter(resolution -> firstResolutionId.equals(resolution.getId()))
                        .findFirst().orElseThrow().getVariant());
    }

    private @NonNull ResolutionBindingId minimumBindingId(
            final @NonNull List<ResolutionBinding> bindings) {
        return bindings.stream()
                .map(ResolutionBinding::getId)
                .min(Comparator
                        .comparing((ResolutionBindingId id) ->
                                id.getValue().resolutionId().getValue())
                        .thenComparing(id ->
                                id.getValue().catalogBindingId().getValue()))
                .orElseThrow();
    }

    private int compareBindingIds(
            final @NonNull ResolutionBindingId left,
            final @NonNull ResolutionBindingId right) {
        final int resolutionOrder = left.getValue().resolutionId().getValue()
                .compareTo(right.getValue().resolutionId().getValue());
        if (resolutionOrder != 0) {
            return resolutionOrder;
        }
        return left.getValue().catalogBindingId().getValue()
                .compareTo(right.getValue().catalogBindingId().getValue());
    }

    private @NonNull ResolutionGroupId deterministicGroupId(
            final @NonNull List<ResolutionBinding> component,
            final @NonNull ResolutionGroupVariant variant,
            final int collisionIndex) {
        final ResolutionBindingId minimumId = minimumBindingId(component);
        final String groupType;
        final String brandCode;
        if (variant instanceof ResolutionGroupVariant.Article article) {
            groupType = "ARTICLE";
            brandCode = article.brandCode().name();
        } else {
            groupType = "SIZE";
            brandCode = "";
        }
        final String canonicalKey = String.join(
                "|",
                "SRS-CATALOG-RESOLUTION-GROUP-V1",
                groupType,
                brandCode,
                minimumId.getValue().resolutionId().getValue().toString(),
                minimumId.getValue().catalogBindingId().getValue().toString());
        final String key = collisionIndex == 0
                ? canonicalKey
                : canonicalKey + "|" + collisionIndex;
        return new ResolutionGroupId(UUID.nameUUIDFromBytes(
                key.getBytes(StandardCharsets.UTF_8)));
    }

    private int findRoot(final int @NonNull [] parent, final int index) {
        if (parent[index] != index) {
            parent[index] = findRoot(parent, parent[index]);
        }
        return parent[index];
    }

    private void union(final int @NonNull [] parent, final int left, final int right) {
        final int leftRoot = findRoot(parent, left);
        final int rightRoot = findRoot(parent, right);
        if (leftRoot == rightRoot) {
            return;
        }
        if (leftRoot < rightRoot) {
            parent[rightRoot] = leftRoot;
        } else {
            parent[leftRoot] = rightRoot;
        }
    }

    private record IdCandidate(
            @NonNull ResolutionGroupId groupId,
            int componentIndex,
            long overlap,
            @NonNull ResolutionBindingId minimumBindingId) {
    }
}
