package demo.catalog.application.mapper;

import demo.catalog.application.ports.input.service.CatalogApplicationService.ArticleCatalogBindingResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogBindingResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogEntryResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterCommand;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterResult;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogBindingTransferResult;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;

public final class CatalogEntryDataMapper {
    public CatalogEntry.Draft toCatalogEntry(final RegisterCommand command) {
        return new CatalogEntry.Draft(command.bindings().stream().map(CatalogBinding.Draft::new).toList());
    }

    public CatalogEntryResult toEntryResult(final CatalogEntry entry) {
        return new CatalogEntryResult(entry.id(), entry.bindings().stream()
                .<CatalogBindingResult>map(binding -> new ArticleCatalogBindingResult(binding.id(), binding.text()))
                .toList());
    }

    public RegisterResult toRegisterResult(final CatalogEntryRegisteredEvent event) {
        return new RegisterResult(toEntryResult(event.entry()), event.added().stream()
                .map(binding -> binding.id()).toList());
    }

    public CatalogBindingTransferResult toTransferResult(final CatalogBindingsTransferredEvent event) {
        return new CatalogBindingTransferResult(event.sourceId(), event.targetId(), event.moved());
    }
}
