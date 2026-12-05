package demo.integration.application.ports.output.repository;

import demo.common.domain.valueobject.IntegrationId;
import demo.integration.application.saga.SagaStatus;
import demo.integration.domain.entity.Integration;

import java.util.Optional;
import java.util.UUID;

public interface IntegrationRepository {
    record SagaRow(Integration integration, UUID eventId, UUID sagaId, SagaStatus status) {}

    Optional<SagaRow> byEvent(UUID eventId);
    Optional<SagaRow> byIntegration(IntegrationId id);
}
