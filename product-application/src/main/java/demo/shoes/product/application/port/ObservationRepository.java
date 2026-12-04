package demo.shoes.product.application.port;

import demo.shoes.product.domain.Observation;
import demo.shoes.product.domain.ObservationInterpretation;
import demo.shoes.product.domain.Observation.Listing;

import java.util.Optional;

public interface ObservationRepository {
    Optional<Observation> findById(String observationId);
    Optional<Observation> current(Listing listing);
    void append(Observation observation, boolean selectAsCurrent);
    ObservationInterpretation interpretation(String observationId);
    void updateInterpretation(String observationId, ObservationInterpretation interpretation);
}
