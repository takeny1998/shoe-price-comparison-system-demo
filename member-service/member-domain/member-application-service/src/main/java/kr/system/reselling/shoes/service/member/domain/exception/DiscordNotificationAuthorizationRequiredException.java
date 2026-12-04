package kr.system.reselling.shoes.service.member.domain.exception;

import org.jspecify.annotations.NonNull;

import kr.system.reselling.shoes.domain.valueobject.MemberId;

public class DiscordNotificationAuthorizationRequiredException
        extends RuntimeException {

    public DiscordNotificationAuthorizationRequiredException(
            final @NonNull MemberId memberId) {

        super(
                "Discord 알림 활성화를 위해 Discord authorization이 필요합니다. memberId=%s"
                        .formatted(memberId.getValue())
        );
    }
}
