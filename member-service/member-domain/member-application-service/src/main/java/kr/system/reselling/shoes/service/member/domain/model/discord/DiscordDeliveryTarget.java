package kr.system.reselling.shoes.service.member.domain.model.discord;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.MemberId;

public record DiscordDeliveryTarget(
        @NonNull MemberId memberId,
        @NonNull String discordUserId,
        @NonNull String dmChannelId
) {
}
