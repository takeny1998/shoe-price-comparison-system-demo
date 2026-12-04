package kr.system.reselling.shoes.service.catalog.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntryVariant;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.domain.valueobject.CatalogEntryId;

import java.util.List;
import java.util.Optional;

public interface CatalogEntryRepository {

    Optional<CatalogEntry> findById(@NonNull CatalogEntryId catalogEntryId);

    List<CatalogEntry> findByBindings(
            @NonNull CatalogEntryVariant variant,
            @NonNull List<CatalogBinding> bindings);

    List<CatalogEntry> findAllMatched(@NonNull List<Resolution> resolutions);

    void save(@NonNull CatalogEntry catalogEntry);

    void saveAll(@NonNull List<CatalogEntry> catalogEntries);
}
