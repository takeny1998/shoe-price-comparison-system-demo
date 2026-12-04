package kr.system.reselling.shoes.service.integration.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.service.integration.domain.valueobject.TrackingId;

import java.util.Optional;

public interface IntegrationRepository {

    @NonNull Integration save(@NonNull Integration integration);

    Optional<Integration> findById(@NonNull IntegrationId integrationId);

    Optional<Integration> findByTrackingId(@NonNull TrackingId trackingId);

    boolean existsByObservationId(@NonNull ObservationId observationId);

}
