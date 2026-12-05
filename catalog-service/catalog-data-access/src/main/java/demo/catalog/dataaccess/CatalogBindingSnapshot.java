package demo.catalog.dataaccess;

import demo.catalog.domain.valueobject.CatalogBindingId;
import demo.common.domain.BindingText;

record CatalogBindingSnapshot(CatalogBindingId id, BindingText text) {}
