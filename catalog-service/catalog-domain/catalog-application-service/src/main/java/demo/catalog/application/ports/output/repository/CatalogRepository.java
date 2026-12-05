package demo.catalog.application.ports.output.repository;

import demo.catalog.application.ports.input.CatalogQueryInputPort.BindingView;
import demo.catalog.domain.entity.CatalogEntry;
import demo.common.domain.valueobject.BindingText;
import demo.common.domain.valueobject.CatalogEntryId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CatalogRepository {
    List<CatalogEntry> findOwners(BindingText text);
    Optional<CatalogEntry> findById(CatalogEntryId id);
    Optional<BindingView> result(UUID eventId);
}
