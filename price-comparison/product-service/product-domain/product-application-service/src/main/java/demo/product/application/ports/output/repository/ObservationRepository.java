package demo.product.application.ports.output.repository;

import demo.common.domain.valueobject.ObservationId;
import demo.product.domain.entity.Observation;
import java.util.Optional;

public interface ObservationRepository {
    Optional<Observation> findById(ObservationId id);

    void save(Observation observation);
}
