package demo.opportunity.application.outbox.model.notification;

import java.util.UUID;
import lombok.Builder;

@Builder
public record NotificationOutboxMessage(UUID messageId, UUID flowId, UUID sagaId, String type, NotificationEventPayload payload) {
    public static final String PROFITABILITY_NOTIFICATION_FLOW_NAME = "ProfitabilityNotificationFlow";
}
