package demo.shoes.catalog.application.port;

import demo.shoes.catalog.domain.ListingBinding.Key;
import demo.shoes.catalog.domain.ListingBinding.Target;

import java.util.Optional;

public interface CatalogInput {
    record Mapping(Target target, long revision) {}

    Mapping link(Key key, Target target);
    Mapping revise(Key key, long expectedRevision, Target target);
    Optional<Mapping> findBinding(Key key);
}
