package kr.system.reselling.shoes.service.catalog.domain.mapper;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntryVariant;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.ArticleCatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.CatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.RegisterResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.SizeCatalogBindingResult;
import kr.system.reselling.shoes.service.catalog.domain.ports.input.service.CatalogApplicationService.RegisterCommand;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.BindingText;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class CatalogEntryDataMapper {

    public CatalogEntryVariant toCatalogEntryVariant(final @NonNull RegisterCommand command) {
        return switch (command.variant()) {
            case ARTICLE -> new CatalogEntryVariant.Article(command.brandCode());
            case SIZE -> new CatalogEntryVariant.Size();
        };
    }

    public List<CatalogBinding> toCatalogBindings(final @NonNull RegisterCommand command) {
        final List<CatalogBinding> bindings = new ArrayList<>();
        for (final String value : command.bindings()) {
            bindings.add(CatalogBinding.builder()
                    .bindingText(new BindingText(value))
                    .build());
        }
        return List.copyOf(bindings);
    }

    public CatalogEntry toCatalogEntry(final @NonNull CatalogEntryVariant variant) {
        return CatalogEntry.builder()
                .variant(variant)
                .build();
    }

    public List<CatalogBindingResult> toCatalogBindingResults(
            final @NonNull CatalogEntry catalogEntry) {
        final List<CatalogBindingResult> results = new ArrayList<>();

        for (final CatalogBinding binding : catalogEntry.getBindings()) {
            if (catalogEntry.getVariant()
                    instanceof CatalogEntryVariant.Article article) {
                results.add(new ArticleCatalogBindingResult(
                        binding.getId().getValue(),
                        catalogEntry.getId().getValue(),
                        "ARTICLE",
                        article.brandCode(),
                        binding.getBindingText().value()));
                continue;
            }

            results.add(new SizeCatalogBindingResult(
                    binding.getId().getValue(),
                    catalogEntry.getId().getValue(),
                    "SIZE",
                    binding.getBindingText().value()));
        }

        return List.copyOf(results);
    }

    public RegisterResult toRegisterResult(
            final @NonNull CatalogEntry catalogEntry,
            final @NonNull List<CatalogBinding> addedBindings) {
        return new RegisterResult(
                catalogEntry.getId().getValue(),
                toCatalogBindingResults(catalogEntry),
                addedBindings.stream()
                        .map(CatalogBinding::getId)
                        .map(CatalogBindingId::getValue)
                        .toList());
    }

}
