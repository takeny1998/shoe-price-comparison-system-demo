package demo.integration.application.outbox.model.observation;

import demo.common.domain.valueobject.IntegrationId;
import demo.common.domain.valueobject.ObservationId;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ObservationOutboxMessage<P extends ObservationOutboxMessage.Payload>(
        UUID messageId, UUID flowId, Type type, Optional<ApprovalSaga> saga, P payload) {
    public enum Type { INTEGRATION_SAGA_NAME, PROFIT_RELEASE_FLOW_NAME, OBSERVATION_FLOW_NAME }

    public ObservationOutboxMessage<P> withSaga(final ApprovalSaga current) {
        return new ObservationOutboxMessage<>(messageId, flowId, type, Optional.of(current), payload);
    }

    public <T extends Payload> ObservationOutboxMessage<T> withPayload(final Class<T> payloadType) {
        return new ObservationOutboxMessage<>(messageId, flowId, type, saga, payloadType.cast(payload));
    }

    public sealed interface Payload permits Approval, Release, IntegrationCreatedPayload {}

    @Builder
    public record Approval(IntegrationId integrationId, ObservationId observationId, long revision) implements Payload {}

    public record Release(IntegrationId integrationId) implements Payload {}
}
