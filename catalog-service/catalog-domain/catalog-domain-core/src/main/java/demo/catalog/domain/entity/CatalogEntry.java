package demo.catalog.domain.entity;

import demo.catalog.domain.exception.CatalogEntryDomainException;
import demo.common.domain.valueobject.CatalogEntryId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class CatalogEntry {
    private final CatalogEntryId id;
    private final List<CatalogBinding> bindings;

    public CatalogEntry(final CatalogEntryId id, final List<CatalogBinding> bindings) {
        this.id = id;
        this.bindings = new ArrayList<>(bindings);
    }

    public static Optional<CatalogEntry> registrationTarget(final List<CatalogEntry> matches) {
        if (matches.size() > 1) {
            throw new CatalogEntryDomainException("서로 다른 정규 상품의 식별권이 충돌합니다.");
        }
        return matches.stream().findFirst();
    }

    public record Draft(List<CatalogBinding.Draft> bindings) {
        public CatalogEntry initialize() {
            return new CatalogEntry(new CatalogEntryId(UUID.randomUUID()), List.of());
        }
    }

    public CatalogEntryId id() {
        return id;
    }

    public List<CatalogBinding> bindings() {
        return List.copyOf(bindings);
    }

    public List<CatalogBinding> upsertBindings(final List<CatalogBinding.Draft> candidates) {
        final List<CatalogBinding> added = new ArrayList<>();
        for (final CatalogBinding.Draft draft : candidates) {
            if (bindings.stream().anyMatch(binding -> binding.text().equals(draft.text()))) {
                continue;
            }
            final CatalogBinding candidate = draft.initialize();
            bindings.add(candidate);
            added.add(candidate);
        }
        return List.copyOf(added);
    }

    public void addBindings(final List<CatalogBinding> moved) {
        for (final CatalogBinding binding : moved) {
            if (bindings.stream().noneMatch(existing -> existing.id().equals(binding.id()))) {
                bindings.add(binding);
            }
        }
    }

    public void removeBindings(final List<CatalogBinding> moved) {
        bindings.removeAll(moved);
    }
}
