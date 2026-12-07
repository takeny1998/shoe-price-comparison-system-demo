package demo.member.application.outbox.model.opportunity;

import java.util.UUID;

public record OpportunityOutboxMessage(UUID messageId, UUID flowId, UUID sagaId, OpportunityPayload payload) {
    public static final String PROFITABILITY_NOTIFICATION_FLOW_NAME = "ProfitabilityNotificationFlow";

    public String type() {
        return PROFITABILITY_NOTIFICATION_FLOW_NAME;
    }
}
