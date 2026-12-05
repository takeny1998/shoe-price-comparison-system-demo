package demo.catalog.domain;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;
import demo.catalog.domain.event.CatalogBindingsTransferredEvent;
import demo.catalog.domain.event.CatalogEntryRegisteredEvent;
import java.time.Clock;
import java.util.List;

public final class CatalogDomainServiceImpl implements CatalogDomainService {
    private final Clock clock;

    public CatalogDomainServiceImpl(final Clock clock) {
        this.clock = clock;
    }

    @Override
    public CatalogEntryRegisteredEvent registerEntry(
            final CatalogEntry target, final List<CatalogBinding> bindings) {
        target.initializeIfNot();
        return new CatalogEntryRegisteredEvent(target, target.upsertBindings(bindings), clock.instant());
    }

    @Override
    public CatalogBindingsTransferredEvent transferBindings(final CatalogEntry source, final CatalogEntry target) {
        final List<CatalogBinding> moved = source.bindings();
        source.removeBindings(moved);
        target.addBindings(moved);
        return new CatalogBindingsTransferredEvent(
                source.id(), target.id(), moved.stream().map(CatalogBinding::id).toList(), clock.instant());
    }
}
