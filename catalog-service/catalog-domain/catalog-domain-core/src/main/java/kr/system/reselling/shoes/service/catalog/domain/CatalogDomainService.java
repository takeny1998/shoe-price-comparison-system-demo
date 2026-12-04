package kr.system.reselling.shoes.service.catalog.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.event.CatalogBindingsTransferredEvent;
import kr.system.reselling.shoes.service.catalog.domain.event.CatalogEntryRegisteredEvent;

import java.util.List;

public interface CatalogDomainService {

    @NonNull CatalogEntryRegisteredEvent registerEntry(
            @NonNull CatalogEntry catalogEntry,
            @NonNull List<CatalogBinding> bindings,
            @NonNull List<Resolution> affectedResolutions);

    @NonNull CatalogBindingsTransferredEvent transferBindings(
            @NonNull CatalogEntry source,
            @NonNull CatalogEntry target,
            @NonNull List<Resolution> affectedResolutions);

}
