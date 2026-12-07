package demo.catalog.domain;

import java.util.Optional;
import lombok.RequiredArgsConstructor;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import java.time.Clock;
import java.util.List;

@RequiredArgsConstructor
public final class CatalogDomainServiceImpl implements CatalogDomainService {
    private final Clock clock;

    @Override
    public CatalogEntryRegisteredEvent registerEntry(
            final Optional<CatalogEntry> existing, final CatalogEntry.Draft draft) {
        final CatalogEntry target = existing.orElseGet(draft::initialize);
        return CatalogEntryRegisteredEvent.builder()
                .entry(target)
                .added(target.upsertBindings(draft.bindings()))
                .createdAt(clock.instant())
                .build();
    }

    @Override
    public CatalogBindingsTransferredEvent transferBindings(final CatalogEntry source, final CatalogEntry target) {
        final List<CatalogBinding> moved = source.bindings();
        source.removeBindings(moved);
        target.addBindings(moved);
        return CatalogBindingsTransferredEvent.builder()
                .sourceId(source.id())
                .target(target)
                .moved(moved.stream().map(CatalogBinding::id).toList())
                .createdAt(clock.instant())
                .build();
    }
}
