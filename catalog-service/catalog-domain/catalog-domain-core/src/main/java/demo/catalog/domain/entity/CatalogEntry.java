package demo.catalog.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import demo.catalog.domain.exception.CatalogEntryDomainException;
import demo.common.domain.valueobject.CatalogEntryId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;
import org.jspecify.annotations.Nullable;

public final class CatalogEntry extends AggregateRoot<@Nullable CatalogEntryId> {
    private final List<CatalogBinding> bindings;

    @Builder
    public CatalogEntry(final @Nullable CatalogEntryId id, final List<CatalogBinding> bindings) {
        super(id);
        this.bindings = new ArrayList<>(bindings);
    }

    public static Optional<CatalogEntry> registrationTarget(final List<CatalogEntry> matches) {
        if (matches.size() > 1) {
            throw new CatalogEntryDomainException("서로 다른 정규 상품의 식별권이 충돌합니다.");
        }
        return matches.stream().findFirst();
    }

    public void initializeIfNot() {
        if (id() == null) {
            setId(new CatalogEntryId(UUID.randomUUID()));
        }
    }

    public CatalogEntryId registeredId() {
        return Optional.ofNullable(id()).orElseThrow(
                () -> new CatalogEntryDomainException("등록된 정규 상품의 ID가 필요합니다."));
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
            if (bindings.stream().noneMatch(existing -> existing.bindingId().equals(binding.bindingId()))) {
                bindings.add(binding);
            }
        }
    }

    public void removeBindings(final List<CatalogBinding> moved) {
        bindings.removeAll(moved);
    }
}
