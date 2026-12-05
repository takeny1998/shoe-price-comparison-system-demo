package demo.catalog.domain;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import java.util.List;

public interface CatalogDomainService {
    CatalogEntryRegisteredEvent registerEntry(CatalogEntry target, List<CatalogBinding> bindings);

    CatalogBindingsTransferredEvent transferBindings(CatalogEntry source, CatalogEntry target);
}
