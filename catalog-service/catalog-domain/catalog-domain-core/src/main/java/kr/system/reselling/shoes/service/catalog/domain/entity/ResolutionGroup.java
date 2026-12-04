package kr.system.reselling.shoes.service.catalog.domain.entity;

import org.jspecify.annotations.Nullable;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.entity.AggregateRoot;
import kr.system.reselling.shoes.service.catalog.domain.exception.CatalogDomainException;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupId;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.ResolutionGroupStatus;
import kr.system.reselling.shoes.domain.valueobject.ResolutionStatus;
import lombok.Builder;
import lombok.Getter;
import lombok.experimental.SuperBuilder;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Getter
@SuperBuilder
public class ResolutionGroup extends AggregateRoot<ResolutionGroupId> {

    private ResolutionGroupVariant variant;

    private @Nullable ResolutionGroupStatus status;

    @Builder.Default
    private @NonNull List<ResolutionBinding> bindings = new ArrayList<>();

    public @NonNull List<ResolutionBinding> getBindings() {
        return List.copyOf(bindings);
    }

    public static @NonNull ResolutionGroup rebuild(
            final @NonNull ResolutionGroupId id,
            final @NonNull ResolutionGroupVariant variant,
            final @NonNull List<ResolutionBinding> bindings) {
        final ResolutionGroup group = ResolutionGroup.builder().id(id).variant(variant).build();
        group.addBindings(bindings);
        return group;
    }

    public void initialize() {
        if (getId() != null) {
            throw new CatalogDomainException("이미 초기화된 ResolutionGroup입니다.");
        }
        setId(new ResolutionGroupId(UUID.randomUUID()));
        updateStatus();
    }

    public void addBindings(final @NonNull List<ResolutionBinding> added) {
        for (final ResolutionBinding binding : added) {
            if (binding.getStatus() == ResolutionStatus.UNRESOLVED) {
                continue;
            }
            if (containsBinding(binding.getId())) {
                continue;
            }
            bindings.add(copyBinding(binding));
        }
        updateStatus();
    }

    public void removeBindings(final @NonNull List<ResolutionBinding> removed) {
        final List<ResolutionBinding> retained = new ArrayList<>();
        for (final ResolutionBinding current : bindings) {
            boolean shouldRemove = false;
            for (final ResolutionBinding candidate : removed) {
                if (Objects.equals(current.getId(), candidate.getId())) {
                    shouldRemove = true;
                    break;
                }
            }
            if (!shouldRemove) {
                retained.add(current);
            }
        }
        bindings = retained;
        updateStatus();
    }

    private boolean containsBinding(final kr.system.reselling.shoes.service.catalog.domain.valueobject.@NonNull ResolutionBindingId id) {
        for (final ResolutionBinding binding : bindings) {
            if (Objects.equals(binding.getId(), id)) {
                return true;
            }
        }
        return false;
    }

    private @NonNull ResolutionBinding copyBinding(final @NonNull ResolutionBinding binding) {
        return ResolutionBinding.builder()
                .id(binding.getId())
                .catalogBindingId(binding.getCatalogBindingId())
                .catalogEntryId(binding.getCatalogEntryId())
                .bindingText(binding.getBindingText())
                .status(binding.getStatus())
                .build();
    }

    private void updateStatus() {
        final List<CatalogEntryId> owners = new ArrayList<>();
        for (final ResolutionBinding binding : bindings) {
            if (binding.getStatus() == ResolutionStatus.UNRESOLVED) {
                continue;
            }
            if (!owners.contains(binding.getCatalogEntryId())) {
                owners.add(binding.getCatalogEntryId());
            }
        }
        status = owners.size() >= 2
                ? ResolutionGroupStatus.CONFLICT
                : ResolutionGroupStatus.NORMAL;
    }
}
