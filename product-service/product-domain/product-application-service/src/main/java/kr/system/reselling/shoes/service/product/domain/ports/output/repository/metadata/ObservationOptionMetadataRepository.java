package kr.system.reselling.shoes.service.product.domain.ports.output.repository.metadata;

import org.jspecify.annotations.NonNull;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ObservationOptionMetadataRepository {

    void saveAll(@NonNull List<ObservationOptionMetadata> items);

    @NonNull Optional<ObservationOptionMetadata> findByObservationOptionId(@NonNull UUID observationOptionId);

    @NonNull List<OptionMetadataCandidate> findAllByObservationOptionIds(@NonNull List<UUID> observationOptionIds);
}
