package demo.catalog.dataaccess.mapper;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;

import java.util.List;
import java.util.UUID;

public final class CatalogDataAccessMapper {
    public record BindingSnapshot(UUID id, String text) {}
    public record EntrySnapshot(UUID id, List<BindingSnapshot> bindings) {
        public EntrySnapshot {
            bindings = List.copyOf(bindings);
        }
    }

    public EntrySnapshot toSnapshot(CatalogEntry entry) {
        return new EntrySnapshot(entry.id().value(), entry.bindings().stream()
                .map(binding -> new BindingSnapshot(binding.id().value(), binding.bindingText().value()))
                .toList());
    }

    public CatalogEntry toDomain(EntrySnapshot snapshot) {
        List<CatalogBinding> bindings = snapshot.bindings().stream()
                .map(binding -> new CatalogBinding(new CatalogBindingId(binding.id()), new BindingText(binding.text())))
                .toList();
        return new CatalogEntry(new CatalogEntryId(snapshot.id()), bindings);
    }
}
