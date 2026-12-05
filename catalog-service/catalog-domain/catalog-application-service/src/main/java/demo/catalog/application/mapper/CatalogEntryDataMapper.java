package demo.catalog.application.mapper;

import demo.catalog.application.ports.input.CatalogApplicationService.BindingResult;
import demo.catalog.application.ports.input.CatalogApplicationService.CatalogEntryResult;
import demo.catalog.application.ports.input.CatalogApplicationService.RegisterCommand;
import demo.catalog.application.ports.input.CatalogApplicationService.RegisterResult;
import demo.catalog.application.ports.input.CatalogApplicationService.TransferResult;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import java.util.List;

public final class CatalogEntryDataMapper {
    public List<CatalogBinding> toCatalogBindings(final RegisterCommand command) {
        return command.bindings().stream().map(text -> new CatalogBinding(null, text)).toList();
    }

    public CatalogEntry toCatalogEntry() {
        return new CatalogEntry(null, List.of());
    }

    public CatalogEntryResult toEntryResult(final CatalogEntry entry) {
        return new CatalogEntryResult(entry.id(), entry.bindings().stream()
                .map(binding -> new BindingResult(binding.id(), binding.text()))
                .toList());
    }

    public RegisterResult toRegisterResult(final CatalogEntryRegisteredEvent event) {
        return new RegisterResult(toEntryResult(event.entry()), event.added().stream()
                .map(CatalogBinding::id).toList());
    }

    public TransferResult toTransferResult(final CatalogBindingsTransferredEvent event) {
        return new TransferResult(event.sourceId(), event.targetId(), event.moved());
    }
}
