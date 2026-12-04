package kr.system.reselling.shoes.service.integration.domain;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.service.integration.domain.entity.Integration;
import kr.system.reselling.shoes.service.integration.domain.exception.IntegrationNotFoundException;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.domain.valueobject.IntegrationId;
import kr.system.reselling.shoes.saga.SagaStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class IntegrationSagaHelper {

    private final IntegrationRepository integrationRepository;

    @Transactional(readOnly = true)
    public @NonNull Integration findIntegration(final @NonNull UUID integrationId) {
        return integrationRepository
                .findById(new IntegrationId(integrationId))
                .orElseThrow(() -> new IntegrationNotFoundException("Integration을 찾을 수 없습니다: " + integrationId));
    }

    @NonNull SagaStatus integrationStatusToSagaStatus(final @NonNull IntegrationStatus status) {
        return switch (status) {
            case PENDING -> SagaStatus.STARTED;
            case CONTRIBUTED -> SagaStatus.PROCESSING;
            case APPROVED -> SagaStatus.SUCCEEDED;
            case CANCELLING -> SagaStatus.COMPENSATING;
            case CANCELLED -> SagaStatus.COMPENSATED;
        };
    }
    SagaStatus[] getAcceptanceResponseTarget(final @NonNull IntegrationApprovalStatus status) {
        return switch (status) {
            case APPROVED, CANCELLED, FAILED -> new SagaStatus[]{SagaStatus.PROCESSING};
        };
    }
}
