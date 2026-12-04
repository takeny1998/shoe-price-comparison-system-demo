package kr.system.reselling.shoes.service.member.domain.outbox.model.subscriptionchannel;

import com.fasterxml.jackson.annotation.JsonProperty;
import kr.system.reselling.shoes.domain.valueobject.NotificationChannel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.util.UUID;

@Getter
@Builder
@AllArgsConstructor
public class SubscriptionChannelPayload {

    @JsonProperty
    private UUID memberId;

    @JsonProperty
    private NotificationChannel channel;
}
