package demo.catalog.application.ports.output.repository;

import demo.common.domain.valueobject.BindingText;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.valueobject.CatalogEntryId;
import java.util.List;
import java.util.Optional;

public interface CatalogEntryRepository {
    Optional<CatalogEntry> findById(CatalogEntryId id);

    List<CatalogEntry> findByBindings(List<BindingText> candidates);

    void save(CatalogEntry entry);

    void saveAll(List<CatalogEntry> entries);
}
