package kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata;

import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ProductMetadataRepository {

    void save(@NonNull ProductMetadata metadata);

    @NonNull Optional<ProductMetadata> findById(@NonNull UUID productId);

    @NonNull List<ProductMetadata> findAllByIds(@NonNull Set<UUID> productIds);
}
