package demo.catalog.application;

import demo.catalog.domain.CatalogBinding;

import java.util.Optional;

public interface CatalogInput {
    CatalogBinding bind(String listing, String variant);
    CatalogBinding rebind(String listing, String variant);
    Optional<CatalogBinding> resolve(String listing);
}
