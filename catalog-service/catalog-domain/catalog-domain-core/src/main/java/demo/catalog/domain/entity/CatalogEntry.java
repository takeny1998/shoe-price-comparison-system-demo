package demo.catalog.domain.entity;

import java.util.Objects;
import org.jspecify.annotations.Nullable;
import demo.common.domain.CatalogEntryId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class CatalogEntry {
    private @Nullable CatalogEntryId id;
    private final List<CatalogBinding> bindings;

    public CatalogEntry(final @Nullable CatalogEntryId id, final List<CatalogBinding> bindings) {
        this.id = id;
        this.bindings = new ArrayList<>(bindings);
    }

    public static Optional<CatalogEntry> registrationTarget(final List<CatalogEntry> matches) {
        if (matches.size() > 1) {
            throw new IllegalStateException("서로 다른 정규 상품의 식별권이 충돌합니다.");
        }
        return matches.stream().findFirst();
    }

    public void initializeIfNot() {
        if (id == null) {
            id = new CatalogEntryId(UUID.randomUUID());
            bindings.forEach(CatalogBinding::initializeIfNot);
        }
    }

    public CatalogEntryId id() {
        return Objects.requireNonNull(id, "CatalogEntry.id 초기화가 필요합니다.");
    }

    public List<CatalogBinding> bindings() {
        return List.copyOf(bindings);
    }

    public List<CatalogBinding> upsertBindings(final List<CatalogBinding> candidates) {
        final List<CatalogBinding> added = new ArrayList<>();
        for (final CatalogBinding candidate : candidates) {
            if (bindings.stream().anyMatch(binding -> binding.text().equals(candidate.text()))) {
                continue;
            }
            candidate.initializeIfNot();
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
