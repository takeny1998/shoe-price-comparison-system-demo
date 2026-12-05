package demo.catalog.domain.entity;

import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public final class CatalogEntry {
    private CatalogEntryId id;
    private final List<CatalogBinding> bindings;

    public CatalogEntry(CatalogEntryId id, List<CatalogBinding> bindings) {
        this.id = id;
        this.bindings = new ArrayList<>(bindings);
    }

    public CatalogEntryId id() {
        return id;
    }

    public List<CatalogBinding> bindings() {
        return List.copyOf(bindings);
    }

    public static Optional<CatalogEntry> registrationTarget(List<CatalogEntry> matchedEntries) {
        if (matchedEntries.size() > 1) {
            throw new IllegalStateException("외부 상품에 소유 상품이 여러 개 있습니다.");
        }
        return matchedEntries.stream().findFirst();
    }

    public void initialize() {
        if (id != null) {
            throw new IllegalStateException("이미 초기화된 상품입니다.");
        }
        id = new CatalogEntryId(UUID.randomUUID());
        bindings.forEach(CatalogBinding::initializeIfNot);
    }

    public void initializeIfNot() {
        if (id == null) {
            initialize();
        }
    }

    public Optional<CatalogBinding> binding(BindingText text) {
        return bindings.stream().filter(binding -> binding.bindingText().equals(text)).findFirst();
    }

    public List<CatalogBinding> upsertBindings(List<CatalogBinding> candidates) {
        ArrayList<CatalogBinding> added = new ArrayList<CatalogBinding>();
        for (CatalogBinding candidate : candidates) {
            if (binding(candidate.bindingText()).isEmpty()) {
                candidate.initializeIfNot();
                bindings.add(candidate);
                added.add(candidate);
            }
        }
        return List.copyOf(added);
    }

    public void addBindings(List<CatalogBinding> added) {
        bindings.addAll(added);
    }

    public void removeBindings(List<CatalogBinding> removed) {
        bindings.removeAll(removed);
    }
}
