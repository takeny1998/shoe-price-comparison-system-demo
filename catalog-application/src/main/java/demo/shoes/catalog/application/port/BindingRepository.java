package demo.shoes.catalog.application.port;

import demo.shoes.catalog.domain.ListingBinding;
import demo.shoes.catalog.domain.ListingBinding.Key;

import java.util.Optional;
import java.util.function.Function;

public interface BindingRepository {
    Optional<ListingBinding> find(Key key);
    ListingBinding update(Key key, Function<Optional<ListingBinding>, ListingBinding> rule);
}
