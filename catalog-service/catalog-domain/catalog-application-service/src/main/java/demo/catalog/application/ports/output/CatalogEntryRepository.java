package demo.catalog.application.ports.output;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.CatalogEntryId;
import java.util.List;
import java.util.Optional;

public interface CatalogEntryRepository {
    Optional<CatalogEntry> findById(CatalogEntryId id);

    List<CatalogEntry> findByBindings(List<CatalogBinding> candidates);

    void save(CatalogEntry entry);

    void saveAll(List<CatalogEntry> entries);
}
