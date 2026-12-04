package kr.system.reselling.shoes.service.integration.domain.outbox.scheduler.observation;

import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.IntegrationApprovalEventPayload;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ObservationOutboxMessage;
import kr.system.reselling.shoes.service.integration.domain.outbox.model.observation.ProfitReleaseEventPayload;
import kr.system.reselling.shoes.service.integration.domain.ports.output.repository.ObservationOutboxRepository;
import kr.system.reselling.shoes.service.integration.domain.valueobject.IntegrationStatus;
import kr.system.reselling.shoes.outbox.OutboxStatus;
import kr.system.reselling.shoes.saga.SagaStatus;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ObservationOutboxHelperTest {

    @Test
    void persistsProfitReleaseRequestWithApprovalSagaIdentity() throws Exception {
        final ObservationOutboxRepository repository = mock(ObservationOutboxRepository.class);
        final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
        final Instant createdAt = Instant.parse("2026-09-01T10:00:20Z");
        final UUID sagaId = UUID.randomUUID();
        final UUID integrationId = UUID.randomUUID();
        final ObservationOutboxHelper helper = new ObservationOutboxHelper(
                repository,
                objectMapper,
                Clock.fixed(createdAt, ZoneOffset.UTC));
        when(repository.save(any(ObservationOutboxMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        helper.saveProfitReleaseMessage(sagaId, integrationId, createdAt);

        final var saved = org.mockito.ArgumentCaptor.forClass(ObservationOutboxMessage.class);
        org.mockito.Mockito.verify(repository).save(saved.capture());
        assertThat(saved.getValue().getType()).isEqualTo("profit-release");
        assertThat(saved.getValue().getFlowId()).isEqualTo(sagaId);
        assertThat(saved.getValue().getSagaId()).isEqualTo(sagaId);
        assertThat(saved.getValue().getIntegrationStatus()).isEqualTo(IntegrationStatus.APPROVED);
        assertThat(saved.getValue().getSagaStatus()).isEqualTo(SagaStatus.SUCCEEDED);
        assertThat(saved.getValue().getOutboxStatus()).isEqualTo(OutboxStatus.STARTED);
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(createdAt);
        assertThat(objectMapper.readValue(saved.getValue().getPayload(), ProfitReleaseEventPayload.class))
                .isEqualTo(new ProfitReleaseEventPayload(integrationId, createdAt));
    }

    @Test
    void approvalOutboxUsesIntegrationEventCreatedAtAsPublicCreatedAt() throws Exception {
        final ObservationOutboxRepository repository = mock(ObservationOutboxRepository.class);
        final ObjectMapper objectMapper = mock(ObjectMapper.class);
        final Instant eventCreatedAt = Instant.parse("2026-09-01T10:00:10Z");
        final Clock clock = Clock.fixed(Instant.parse("2026-09-01T10:00:30Z"), ZoneOffset.UTC);
        final ObservationOutboxHelper helper = new ObservationOutboxHelper(repository, objectMapper, clock);
        final IntegrationApprovalEventPayload payload = IntegrationApprovalEventPayload.builder()
                .integrationId(UUID.randomUUID())
                .observationId(UUID.randomUUID())
                .revision(4L)
                .productIntegrationStatus("PENDING")
                .integratedAt(Instant.parse("2026-09-01T10:00:00Z"))
                .createdAt(eventCreatedAt)
                .build();
        when(objectMapper.writeValueAsString(payload)).thenReturn("{}");
        when(repository.save(any(ObservationOutboxMessage.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        helper.saveApprovalOutboxMessage(payload, IntegrationStatus.PENDING, SagaStatus.STARTED,
                OutboxStatus.STARTED, UUID.randomUUID());

        final var saved = org.mockito.ArgumentCaptor.forClass(ObservationOutboxMessage.class);
        org.mockito.Mockito.verify(repository).save(saved.capture());
        assertThat(saved.getValue().getCreatedAt()).isEqualTo(eventCreatedAt);
    }
}
