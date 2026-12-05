package demo.catalog.domain.event;

import demo.catalog.domain.entity.CatalogBinding;
import demo.catalog.domain.entity.CatalogEntry;

import java.time.Instant;
import java.util.List;

public record CatalogEntryRegisteredEvent(CatalogEntry catalogEntry, List<CatalogBinding> addedBindings,
                                          Instant createdAt) {}
