package demo.product.application.ports.output.repository;

import java.util.Optional;
import java.util.UUID;

@FunctionalInterface
public interface ProductCatalogLookup {
    Optional<UUID> resolve(String bindingText);
}
