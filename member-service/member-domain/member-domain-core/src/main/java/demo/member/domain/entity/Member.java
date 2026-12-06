package demo.member.domain.entity;

import demo.member.domain.valueobject.NotificationSettings;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.MemberId;
import java.util.UUID;

@Accessors(fluent = true)
@AllArgsConstructor
public final class Member {
    @Getter
    private final MemberId id;
    @Getter
    private NotificationSettings settings;

    public record Draft(NotificationSettings settings) {
        public Member initialize() {
            return new Member(new MemberId(UUID.randomUUID()), settings);
        }
    }

    public void replaceNotificationSettings(final NotificationSettings updated) {
        settings = updated;
    }
}
