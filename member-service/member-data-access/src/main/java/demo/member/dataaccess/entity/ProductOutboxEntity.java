package demo.member.dataaccess.entity;

import demo.member.application.outbox.model.product.ProductEventPayload;
import demo.saga.SagaStatus;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ProductOutboxEntity(
        String type,
        UUID messageId,
        UUID sagaId,
        ProductEventPayload payload,
        SagaStatus sagaStatus) {}
