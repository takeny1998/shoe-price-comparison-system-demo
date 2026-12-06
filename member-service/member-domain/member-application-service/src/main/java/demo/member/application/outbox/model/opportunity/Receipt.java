package demo.member.application.outbox.model.opportunity;

import java.util.UUID;

public record Receipt(UUID messageId, UUID flowId, UUID sagaId, OpportunityPayload payload) {}
