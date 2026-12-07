package demo.catalog.domain;

import java.util.List;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;

public interface CatalogDomainService {
    CatalogEntryRegisteredEvent registerEntry(CatalogEntry target, List<CatalogBinding> candidates);

    CatalogBindingsTransferredEvent transferBindings(CatalogEntry source, CatalogEntry target);
}
