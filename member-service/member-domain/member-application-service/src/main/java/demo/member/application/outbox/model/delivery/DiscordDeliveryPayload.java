package demo.member.application.outbox.model.delivery;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import java.util.UUID;

public record DiscordDeliveryPayload(UUID notificationId, MemberId memberId, Money profit) {}
