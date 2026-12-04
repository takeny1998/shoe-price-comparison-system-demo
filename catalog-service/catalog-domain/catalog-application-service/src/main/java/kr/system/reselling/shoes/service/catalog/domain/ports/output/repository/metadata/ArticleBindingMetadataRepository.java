package kr.system.reselling.shoes.service.catalog.domain.ports.output.repository.metadata;

import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public interface ArticleBindingMetadataRepository {

    void saveAll(@NonNull List<ArticleBindingMetadata> metadata);

    Optional<ArticleBindingMetadata> findById(@NonNull UUID catalogBindingId);

    List<ArticleBindingMetadata> findAllByIds(@NonNull Set<UUID> catalogBindingIds);
}
