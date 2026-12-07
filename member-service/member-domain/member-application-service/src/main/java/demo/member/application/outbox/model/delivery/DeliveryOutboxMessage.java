package demo.member.application.outbox.model.delivery;

import java.util.UUID;
import lombok.Builder;

@Builder
public record DeliveryOutboxMessage(UUID messageId, DiscordDeliveryPayload payload) {
    public static final String PROFITABILITY_NOTIFICATION_FLOW_NAME = "ProfitabilityNotificationFlow";

    public String type() {
        return PROFITABILITY_NOTIFICATION_FLOW_NAME;
    }
}
