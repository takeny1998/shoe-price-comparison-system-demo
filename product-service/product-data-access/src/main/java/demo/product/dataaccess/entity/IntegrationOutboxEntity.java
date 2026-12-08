package demo.product.dataaccess.entity;

import demo.product.application.outbox.model.integration.IntegrationOutboxMessage;
import java.util.Optional;
import java.util.UUID;
import lombok.Builder;

@Builder
public record IntegrationOutboxEntity(
        UUID messageId,
        UUID flowId,
        Optional<UUID> sagaId,
        IntegrationOutboxMessage.Type type,
        IntegrationOutboxMessage.Payload payload) {}
