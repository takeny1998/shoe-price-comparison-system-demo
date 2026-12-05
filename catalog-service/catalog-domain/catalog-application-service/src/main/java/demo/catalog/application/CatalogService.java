package demo.catalog.application;

import demo.catalog.domain.CatalogBinding;

import java.util.Optional;

public final class CatalogService implements CatalogInput {
    public interface Store {
        Optional<CatalogBinding> find(String listing);
        void save(String listing, CatalogBinding binding);
    }

    private final Store store;

    public CatalogService(Store store) {
        this.store = store;
    }

    @Override
    public CatalogBinding bind(String listing, String variant) {
        if (listing.isBlank() || variant.isBlank()) {
            throw new IllegalArgumentException("외부 목록과 정규 상품이 필요합니다.");
        }
        var binding = CatalogBinding.bind(store.find(listing).orElse(null), variant);
        store.save(listing, binding);
        return binding;
    }

    @Override
    public CatalogBinding rebind(String listing, String variant) {
        if (variant.isBlank()) {
            throw new IllegalArgumentException("정규 상품이 필요합니다.");
        }
        var binding = store.find(listing).orElseThrow(
                () -> new IllegalStateException("먼저 외부 목록을 연결해야 합니다.")).rebind(variant);
        store.save(listing, binding);
        return binding;
    }

    @Override
    public Optional<CatalogBinding> resolve(String listing) {
        return store.find(listing);
    }
}
