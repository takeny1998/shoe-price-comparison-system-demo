package demo.member.domain;

import demo.common.domain.MemberId;
import java.util.UUID;

public final class Member {
    private MemberId id;
    private NotificationSettings settings;

    public Member(final MemberId id, final NotificationSettings settings) {
        this.id = id;
        this.settings = settings;
    }

    public MemberId id() { return id; }
    public NotificationSettings settings() { return settings; }

    public void initialize() {
        id = new MemberId(UUID.randomUUID());
    }

    public void replaceNotificationSettings(final NotificationSettings updated) {
        settings = updated;
    }
}
