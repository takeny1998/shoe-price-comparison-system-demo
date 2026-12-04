package kr.system.reselling.shoes.service.product.domain.ports.output.repository;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.domain.valueobject.ObservationId;
import kr.system.reselling.shoes.service.product.domain.entity.IntegrationApproval;

import java.util.List;
import java.util.Optional;

public interface IntegrationApprovalRepository {

    @NonNull IntegrationApproval save(@NonNull IntegrationApproval integrationApproval);

    @NonNull Optional<IntegrationApproval> findByIntegrationId(@NonNull IntegrationId integrationId);

    List<IntegrationApproval> findByObservationId(@NonNull ObservationId observationId);

}
