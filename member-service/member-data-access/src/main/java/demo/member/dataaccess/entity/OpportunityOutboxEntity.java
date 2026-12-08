package demo.member.dataaccess.entity;

import demo.member.application.outbox.model.opportunity.OpportunityPayload;
import java.util.UUID;
import lombok.Builder;

@Builder
public record OpportunityOutboxEntity(
        String type,
        UUID messageId,
        UUID flowId,
        UUID sagaId,
        OpportunityPayload payload) {}
