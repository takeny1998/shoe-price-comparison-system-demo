package demo.catalog.application.mapper;

import demo.catalog.application.ports.input.CatalogQueryInputPort.BindingView;
import demo.catalog.application.ports.output.message.CatalogOutbox.BindingChanged;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;

import java.util.UUID;

public final class CatalogApplicationMapper {
    public BindingView toView(CatalogEntry entry, CatalogBinding binding) {
        return new BindingView(entry.id().value(), binding.id().value(), binding.bindingText().value());
    }

    public BindingChanged toBindingChanged(UUID eventId, UUID sourceId, BindingView binding) {
        return new BindingChanged(eventId, sourceId, binding.entryId(), binding.bindingId(), binding.text());
    }
}
