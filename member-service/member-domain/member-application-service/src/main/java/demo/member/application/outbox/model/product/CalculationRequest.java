package demo.member.application.outbox.model.product;

import java.util.UUID;

public record CalculationRequest(UUID messageId, UUID sagaId, ProductEventPayload payload) {}
