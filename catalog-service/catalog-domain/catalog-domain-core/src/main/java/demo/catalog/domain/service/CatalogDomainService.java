package demo.catalog.domain.service;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.valueobject.BindingText;

import java.util.List;

public interface CatalogDomainService {
    CatalogEntryRegisteredEvent registerEntry(CatalogEntry target, List<CatalogEntry> owners, BindingText text);

    CatalogBinding transferBindings(CatalogEntry source, CatalogEntry target, List<CatalogEntry> owners,
                                    CatalogBindingId bindingId, BindingText text);
}
