package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.domain.valueobject.ResolutionId;
import kr.system.reselling.shoes.service.product.domain.entity.Observation;
import kr.system.reselling.shoes.service.product.domain.entity.Product;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface ObservationRepository {

    @NonNull Optional<Observation> findById(@NonNull ObservationId observationId);

    @NonNull Observation insert(@NonNull Observation observation);

    @NonNull Map<Product, Observation> findCurrentByResolutionIdForUpdate(@NonNull ResolutionId resolutionId);

    @NonNull List<Observation> findAllCurrentByResolutionIds(@NonNull List<ResolutionId> resolutionIds);

    void saveReintegrated(@NonNull List<Observation> observations);
}
