package demo.member.application.outbox.model.delivery;

import demo.common.domain.valueobject.MemberId;
import demo.common.domain.valueobject.Money;
import java.util.UUID;
import lombok.Builder;

@Builder
public record DiscordDeliveryPayload(UUID notificationId, MemberId memberId, Money profit) {}
