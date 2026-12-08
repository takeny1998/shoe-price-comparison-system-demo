package demo.catalog.dataaccess.entity;

import demo.catalog.application.outbox.model.product.InterpretationPayload;
import java.util.UUID;
import lombok.Builder;

@Builder
public record ProductOutboxEntity(
        UUID messageId,
        UUID flowId,
        String type,
        InterpretationPayload payload) {}
