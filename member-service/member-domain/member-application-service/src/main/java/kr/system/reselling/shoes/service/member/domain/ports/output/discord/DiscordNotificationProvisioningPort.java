package kr.system.reselling.shoes.service.member.domain.ports.output.discord;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.MemberId;
import kr.system.reselling.shoes.service.member.domain.model.discord.DiscordDeliveryTarget;

import java.net.URI;

public interface DiscordNotificationProvisioningPort {

    @NonNull DiscordAuthorization exchangeAuthorizationCode(
            @NonNull String code,
            @NonNull URI redirectUri
    );

    @NonNull DiscordDeliveryTarget provision(
            @NonNull MemberId memberId,
            @NonNull DiscordAuthorization authorization
    );

    record DiscordAuthorization(
            @NonNull String discordUserId,
            @NonNull String accessToken
    ) {
    }
}
