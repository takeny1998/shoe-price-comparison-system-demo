package demo.member.domain;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.MemberId;
import java.util.UUID;

@Accessors(fluent = true)
@AllArgsConstructor
public final class Member {
    @Getter
    private MemberId id;
    @Getter
    private NotificationSettings settings;

    public void initialize() {
        id = new MemberId(UUID.randomUUID());
    }

    public void replaceNotificationSettings(final NotificationSettings updated) {
        settings = updated;
    }
}
