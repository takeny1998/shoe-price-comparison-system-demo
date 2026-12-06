package demo.catalog.domain;

import java.util.Optional;
import demo.common.domain.BindingText;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import java.util.List;

public interface CatalogDomainService {
    CatalogEntryRegisteredEvent registerEntry(Optional<CatalogEntry> target, List<BindingText> bindings);

    CatalogBindingsTransferredEvent transferBindings(CatalogEntry source, CatalogEntry target);
}
