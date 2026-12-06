package demo.catalog.application.outbox.model.product;

import java.util.UUID;

public record InterpretationRequest(UUID messageId, UUID flowId, InterpretationPayload payload) {}
