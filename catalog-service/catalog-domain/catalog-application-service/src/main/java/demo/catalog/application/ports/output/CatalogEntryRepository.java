package demo.catalog.application.ports.output;

import demo.catalog.application.ports.output.CatalogInterpretationStore.InterpretationRequest;
import demo.common.domain.BindingText;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.CatalogEntryId;
import java.util.List;
import java.util.Optional;

public interface CatalogEntryRepository {
    Optional<CatalogEntry> findById(CatalogEntryId id);

    List<CatalogEntry> findByBindings(List<BindingText> candidates);

    void save(CatalogEntry entry);

    void saveTransfer(List<CatalogEntry> entries, List<InterpretationRequest> reinterpretations);
}
