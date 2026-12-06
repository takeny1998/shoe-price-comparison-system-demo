package demo.catalog.domain;

import java.util.Optional;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;

public interface CatalogDomainService {
    CatalogEntryRegisteredEvent registerEntry(Optional<CatalogEntry> target, CatalogEntry.Draft draft);

    CatalogBindingsTransferredEvent transferBindings(CatalogEntry source, CatalogEntry target);
}
