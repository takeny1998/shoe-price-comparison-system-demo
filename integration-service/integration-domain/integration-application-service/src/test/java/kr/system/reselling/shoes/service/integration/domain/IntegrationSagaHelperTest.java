package kr.system.reselling.shoes.service.integration.domain;

import kr.system.reselling.shoes.domain.valueobject.IntegrationApprovalStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.IntegrationRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class IntegrationSagaHelperTest {

    private final IntegrationRepository integrationRepository = mock(IntegrationRepository.class);
    private final IntegrationSagaHelper helper = new IntegrationSagaHelper(integrationRepository);

    @Test
    void mapsIntegrationLifecycleToSagaLifecycle() {
        assertThat(helper.integrationStatusToSagaStatus(IntegrationStatus.PENDING)).isEqualTo(SagaStatus.STARTED);
        assertThat(helper.integrationStatusToSagaStatus(IntegrationStatus.CONTRIBUTED)).isEqualTo(SagaStatus.PROCESSING);
        assertThat(helper.integrationStatusToSagaStatus(IntegrationStatus.APPROVED)).isEqualTo(SagaStatus.SUCCEEDED);
        assertThat(helper.integrationStatusToSagaStatus(IntegrationStatus.CANCELLING)).isEqualTo(SagaStatus.COMPENSATING);
        assertThat(helper.integrationStatusToSagaStatus(IntegrationStatus.CANCELLED)).isEqualTo(SagaStatus.COMPENSATED);
    }

    @Test
    void mapsCompensationSuccessToProcessingRow() {
        assertThat(helper.getAcceptanceResponseTarget(IntegrationApprovalStatus.CANCELLED))
                .containsExactly(SagaStatus.PROCESSING);
    }

    @Test
    void mapsBusinessFailureToProcessingPhase() {
        assertThat(helper.getAcceptanceResponseTarget(IntegrationApprovalStatus.FAILED))
                .containsExactly(SagaStatus.PROCESSING);
    }
}
