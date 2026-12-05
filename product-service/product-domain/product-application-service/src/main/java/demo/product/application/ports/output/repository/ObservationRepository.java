package demo.product.application.ports.output.repository;

import demo.common.domain.valueobject.ObservationId;
import demo.product.domain.entity.Observation;

import java.util.Optional;
import java.util.UUID;

public interface ObservationRepository {
    Optional<Observation> byId(ObservationId id);
    Optional<Observation> byEvent(UUID eventId);
    boolean reinterpreted(UUID eventId);
}
