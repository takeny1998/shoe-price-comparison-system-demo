package demo.catalog.application.ports.output.repository;

import demo.catalog.application.ports.input.CatalogQueryInputPort.BindingView;
import demo.catalog.application.ports.output.message.CatalogOutbox.BindingChanged;
import demo.catalog.domain.entity.CatalogEntry;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CatalogCommitPort {
    void commit(List<CatalogEntry> entries, Optional<BindingChanged> obligation, UUID eventId, BindingView result);
}
