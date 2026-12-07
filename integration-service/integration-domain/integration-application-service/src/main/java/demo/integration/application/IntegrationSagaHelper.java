package demo.integration.application;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.ports.output.repository.IntegrationRepository;
import demo.integration.domain.entity.Integration;
import demo.integration.domain.exception.IntegrationNotFoundException;
import demo.integration.domain.valueobject.IntegrationStatus;
import demo.saga.SagaStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.transaction.annotation.Transactional;

@RequiredArgsConstructor
public class IntegrationSagaHelper {
    private final IntegrationRepository repository;

    @Transactional(readOnly = true)
    public Integration findIntegration(final IntegrationId integrationId) {
        return repository.findById(integrationId).orElseThrow(
                () -> new IntegrationNotFoundException("통합 회차를 찾을 수 없습니다. ID=" + integrationId));
    }

    public SagaStatus integrationStatusToSagaStatus(final IntegrationStatus status) {
        return switch (status) {
            case PENDING -> SagaStatus.STARTED;
            case CONTRIBUTED -> SagaStatus.PROCESSING;
            case APPROVED -> SagaStatus.SUCCEEDED;
            case CANCELLING -> SagaStatus.COMPENSATING;
            case CANCELLED -> SagaStatus.COMPENSATED;
        };
    }
}
