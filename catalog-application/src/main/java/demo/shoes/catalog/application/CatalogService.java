package demo.shoes.catalog.application;

import demo.shoes.catalog.application.port.BindingRepository;
import demo.shoes.catalog.application.port.CatalogInput;
import demo.shoes.catalog.domain.ListingBinding;
import demo.shoes.catalog.domain.ListingBinding.Key;
import demo.shoes.catalog.domain.ListingBinding.Target;

import java.util.Optional;
import java.util.stream.Stream;

public final class CatalogService implements CatalogInput {
    private final BindingRepository bindings;

    public CatalogService(BindingRepository bindings) {
        this.bindings = bindings;
    }

    @Override
    public Mapping link(Key key, Target target) {
        validateBindingInput(key, target);
        var binding = bindings.update(key, current -> current.map(existing -> existing.linkTo(target))
                .orElseGet(() -> ListingBinding.register(key, target)));
        return new Mapping(binding.target(), binding.revision());
    }

    @Override
    public Mapping revise(Key key, long expectedRevision, Target target) {
        validateBindingInput(key, target);
        var binding = bindings.update(key, current -> current
                .orElseThrow(() -> new IllegalStateException("재연결할 목록이 없습니다."))
                .revise(expectedRevision, target));
        return new Mapping(binding.target(), binding.revision());
    }

    @Override
    public Optional<Mapping> findBinding(Key key) {
        return bindings.find(key).map(binding -> new Mapping(binding.target(), binding.revision()));
    }

    private static void validateBindingInput(Key key, Target target) {
        if (key == null || target == null || Stream.of(key.market(), key.listing(), key.variant(),
                target.item(), target.variant()).anyMatch(value -> value == null || value.isBlank())) {
            throw new IllegalArgumentException("시장 목록과 정규 상품·규격이 필요합니다.");
        }
    }
}
