package demo.catalog.application.mapper;

import demo.catalog.application.outbox.model.product.InterpretationPayload;
import demo.catalog.application.ports.input.service.CatalogApplicationService.ArticleCatalogBindingResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogBindingResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogBindingTransferResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.CatalogEntryResult;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterCommand;
import demo.catalog.application.ports.input.service.CatalogApplicationService.RegisterResult;
import demo.catalog.application.ports.output.repository.CatalogBindingReferenceRepository.BindingReference;
import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.application.ports.input.service.CatalogApplicationService.InterpretationCommand;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import demo.common.domain.valueobject.CatalogEntryId;
import java.time.Instant;
import java.util.List;

public final class CatalogEntryDataMapper {
    public CatalogEntry toCatalogEntry() {
        return CatalogEntry.builder().bindings(List.of()).build();
    }

    public List<CatalogBinding> toCatalogBindings(final RegisterCommand command) {
        return command.bindings().stream()
                .map(text -> CatalogBinding.builder().text(text).build())
                .toList();
    }

    public CatalogEntryResult toEntryResult(final CatalogEntry entry) {
        return new CatalogEntryResult(entry.registeredId(), entry.bindings().stream()
                .<CatalogBindingResult>map(binding -> new ArticleCatalogBindingResult(binding.bindingId(), binding.text()))
                .toList());
    }

    public RegisterResult toRegisterResult(final CatalogEntryRegisteredEvent event) {
        return new RegisterResult(toEntryResult(event.entry()), event.added().stream()
                .map(CatalogBinding::bindingId).toList());
    }

    public CatalogBindingTransferResult toTransferResult(final CatalogBindingsTransferredEvent event) {
        return new CatalogBindingTransferResult(event.sourceId(), event.targetId(), event.moved());
    }

    public BindingReference toBindingReference(final CatalogBinding binding, final InterpretationCommand command) {
        return new BindingReference(binding.bindingId(), command.productId(), command.observationId());
    }

    public InterpretationPayload toInterpretationPayload(final BindingReference reference, final CatalogEntryId owner,
                                                         final Instant changedAt) {
        return InterpretationPayload.builder()
                .productId(reference.productId())
                .observationId(reference.observationId())
                .target(owner)
                .changedAt(changedAt)
                .build();
    }
}
