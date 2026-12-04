package kr.system.reselling.shoes.service.catalog.domain.entity;

import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogNotFoundException;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionBindingId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Getter
@SuperBuilder
public class Resolution extends AggregateRoot<ResolutionId> {

    private BindingText resolutionText;

    private @Nullable ResolutionStatus status;

    private ResolutionVariant variant;

    @Builder.Default
    private @NonNull List<ResolutionBinding> bindings = new ArrayList<>();

    @Builder.Default
    private @NonNull List<ResolutionBindingId> addedBindingIds = new ArrayList<>();

    @Builder.Default
    private @NonNull List<ResolutionBindingId> updatedBindingIds = new ArrayList<>();

    public @NonNull List<ResolutionBinding> getBindings() {
        return List.copyOf(bindings);
    }

    public @NonNull List<ResolutionBindingId> getAddedBindingIds() {
        return List.copyOf(addedBindingIds);
    }

    public @NonNull List<ResolutionBindingId> getUpdatedBindingIds() {
        return List.copyOf(updatedBindingIds);
    }

    public void initializeWithId(final @NonNull ResolutionId resolutionId) {
        if (getId() != null) {
            throw new CatalogDomainException("이미 초기화된 Resolution입니다.");
        }
        setId(resolutionId);
        status = ResolutionStatus.PENDING;
    }

    public boolean initializeIfAbsent(final @NonNull ResolutionId resolutionId) {
        if (getId() != null) {
            if (!getId().getValue().equals(resolutionId.getValue())) {
                throw new CatalogDomainException(
                        "동일 논리 키의 ResolutionId가 일치하지 않습니다.");
            }
            return false;
        }
        setId(resolutionId);
        status = ResolutionStatus.PENDING;
        return true;
    }

    public void addBindings(final @NonNull List<ResolutionBinding> added) {
        for (final ResolutionBinding binding : added) {
            if (!bindings.contains(binding)) {
                bindings.add(binding);
            }
        }
        updateState();
    }

    public void upsertBindings(final @NonNull CatalogEntry candidate) {
        upsertBindings(List.of(candidate));
    }

    public void upsertBindings(final @NonNull List<CatalogEntry> candidates) {
        final List<ResolutionBinding> added = createMissingBindings(candidates);

        if (added.isEmpty()) {
            return;
        }

        bindings.addAll(added);
        updateState();

        for (final ResolutionBinding binding : added) {
            addedBindingIds.add(binding.getId());
        }
    }

    public void removeBindings(final @NonNull List<ResolutionBinding> removed) {
        if (bindings.removeAll(removed)) {
            updateState();
        }
    }

    public void replaceBindingOwners(
            final @NonNull List<CatalogBindingId> catalogBindingIds,
            final @NonNull CatalogEntryId catalogEntryId) {
        boolean changed = false;
        for (final ResolutionBinding binding : bindings) {
            if (!catalogBindingIds.contains(binding.getCatalogBindingId())) {
                continue;
            }
            if (Objects.equals(binding.getCatalogEntryId(), catalogEntryId)) {
                continue;
            }
            binding.replaceOwner(catalogEntryId);
            if (!updatedBindingIds.contains(binding.getId())) {
                updatedBindingIds.add(binding.getId());
            }
            changed = true;
        }
        if (changed) {
            updateState();
        }
    }

    public void decideBinding(
            final @NonNull ResolutionBinding binding,
            final @NonNull ResolutionStatus bindingStatus) {
        if (variant instanceof ResolutionVariant.Article
                && bindingStatus == ResolutionStatus.RESOLVED) {
            for (final ResolutionBinding existing : bindings) {
                if (existing != binding
                        && existing.getStatus() == ResolutionStatus.RESOLVED
                        && !Objects.equals(existing.getCatalogEntryId(), binding.getCatalogEntryId())) {
                    throw new CatalogDomainException(
                            "Article Resolution은 둘 이상의 CatalogEntry로 판정될 수 없습니다.");
                }
            }
        }
        binding.updateStatus(bindingStatus);
        if (!updatedBindingIds.contains(binding.getId())) {
            updatedBindingIds.add(binding.getId());
        }
        updateState();
    }

    public @NonNull ResolutionBinding findBindingOrThrow(final @NonNull ResolutionBindingId bindingId) {
        for (final ResolutionBinding binding : bindings) {
            if (Objects.equals(binding.getId(), bindingId)) {
                return binding;
            }
        }
        throw new CatalogNotFoundException(
                "ResolutionBinding not found: " + bindingId.getValue());
    }

    private boolean containsCatalogBinding(
            final @NonNull CatalogBindingId catalogBindingId,
            final @NonNull List<ResolutionBinding> added) {

        for (final ResolutionBinding existing : bindings) {
            if (Objects.equals(
                    existing.getCatalogBindingId(),
                    catalogBindingId)) {
                return true;
            }
        }

        for (final ResolutionBinding candidate : added) {
            if (Objects.equals(
                    candidate.getCatalogBindingId(),
                    catalogBindingId)) {
                return true;
            }
        }

        return false;
    }

    private @NonNull List<ResolutionBinding> createMissingBindings(
            final @NonNull List<CatalogEntry> candidates) {
        final List<ResolutionBinding> added = new ArrayList<>();

        for (final CatalogEntry candidate : candidates) {
            for (final CatalogBinding catalogBinding : candidate.getBindings()) {
                if (!variant.matches(
                        candidate.getVariant(),
                        resolutionText,
                        catalogBinding.getBindingText())) {
                    continue;
                }

                if (containsCatalogBinding(catalogBinding.getId(), added)) {
                    continue;
                }

                final ResolutionBinding relation = ResolutionBinding.builder()
                        .catalogBindingId(catalogBinding.getId())
                        .catalogEntryId(candidate.getId())
                        .bindingText(catalogBinding.getBindingText())
                        .build();
                relation.initialize(
                        getId(),
                        catalogBinding.getId(),
                        candidate.getId());
                added.add(relation);
            }
        }

        return List.copyOf(added);
    }

    private void updateState() {
        status = variant.calculateStatus(getBindings());
    }
}
