package demo.integration.dataaccess.mapper;

import demo.integration.application.outbox.model.observation.ApprovalSaga;
import demo.integration.application.outbox.model.observation.ObservationOutboxMessage;
import demo.integration.dataaccess.entity.ApprovalSagaEmbeddable;
import demo.integration.dataaccess.entity.ObservationOutboxEntity;

public final class ObservationOutboxDataAccessMapper {
    public ObservationOutboxEntity toEntity(final ObservationOutboxMessage<?> message) {
        return ObservationOutboxEntity.builder()
                .messageId(message.messageId())
                .flowId(message.flowId())
                .type(message.type())
                .saga(message.saga().map(saga -> ApprovalSagaEmbeddable.builder()
                        .sagaId(saga.sagaId())
                        .flowId(saga.flowId())
                        .integrationId(saga.integrationId())
                        .contributionId(saga.contributionId())
                        .status(saga.status())
                        .integrationStatus(saga.integrationStatus())
                        .build()))
                .payload(message.payload())
                .build();
    }

    public ObservationOutboxMessage<?> toDomain(final ObservationOutboxEntity entity) {
        return ObservationOutboxMessage.<ObservationOutboxMessage.Payload>builder()
                .messageId(entity.messageId())
                .flowId(entity.flowId())
                .type(entity.type())
                .saga(entity.saga().map(this::toSaga))
                .payload(entity.payload())
                .build();
    }

    public ApprovalSaga toSaga(final ApprovalSagaEmbeddable saga) {
        return ApprovalSaga.builder()
                .sagaId(saga.sagaId())
                .flowId(saga.flowId())
                .integrationId(saga.integrationId())
                .contributionId(saga.contributionId())
                .status(saga.status())
                .integrationStatus(saga.integrationStatus())
                .build();
    }
}
