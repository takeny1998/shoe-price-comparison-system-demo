package kr.system.reselling.shoes.service.catalog.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogBinding;
import kr.system.reselling.shoes.service.catalog.domain.entity.CatalogEntry;
import kr.system.reselling.shoes.service.catalog.domain.entity.Resolution;
import kr.system.reselling.shoes.service.catalog.domain.event.CatalogBindingsTransferredEvent;
import kr.system.reselling.shoes.service.catalog.domain.event.CatalogEntryRegisteredEvent;
import kr.system.reselling.shoes.service.catalog.domain.valueobject.CatalogBindingId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import lombok.RequiredArgsConstructor;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

@RequiredArgsConstructor
public class CatalogDomainServiceImpl implements CatalogDomainService {

    private final Clock clock;

    @Override
    public @NonNull CatalogEntryRegisteredEvent registerEntry(
            final @NonNull CatalogEntry catalogEntry,
            final @NonNull List<CatalogBinding> bindings,
            final @NonNull List<Resolution> resolutions) {
        catalogEntry.initializeIfNot();
        final List<CatalogBinding> addedBindings = catalogEntry.upsertBindings(bindings);
        for (final Resolution resolution : resolutions) {
            resolution.upsertBindings(catalogEntry);
        }

        return CatalogEntryRegisteredEvent.builder()
                .catalogEntry(catalogEntry)
                .addedBindings(addedBindings)
                .createdAt(clock.instant())
                .build();
    }

    @Override
    public @NonNull CatalogBindingsTransferredEvent transferBindings(
            final @NonNull CatalogEntry source,
            final @NonNull CatalogEntry target,
            final @NonNull List<Resolution> resolutions) {
        source.validateBindingTransferTo(target);

        final List<CatalogBinding> movedBindings = source.getBindings();
        final List<CatalogBindingId> movedBindingIds = new ArrayList<>();
        for (final CatalogBinding movedBinding : movedBindings) {
            movedBindingIds.add(movedBinding.getId());
        }
        source.removeBindings(movedBindings);
        target.addBindings(movedBindings);

        final List<ResolutionId> changedResolutionIds = new ArrayList<>();
        for (final Resolution resolution : resolutions) {
            resolution.replaceBindingOwners(
                    movedBindingIds,
                    target.getId());

            if (resolution.getUpdatedBindingIds().isEmpty()) {
                continue;
            }
            changedResolutionIds.add(resolution.getId());
        }

        return CatalogBindingsTransferredEvent.builder()
                .catalogEntry(target)
                .createdAt(clock.instant())
                .changedResolutionIds(changedResolutionIds)
                .build();
    }

}
