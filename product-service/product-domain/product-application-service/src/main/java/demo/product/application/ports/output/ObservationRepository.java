package demo.product.application.ports.output;

import demo.common.domain.ObservationId;
import demo.product.domain.entity.Observation;
import java.util.Optional;

public interface ObservationRepository {
    Optional<Observation> findById(ObservationId id);

    void save(Observation observation);
}
