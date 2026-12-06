package demo.member.domain;

import java.util.Objects;
import org.jspecify.annotations.Nullable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.MemberId;
import java.util.UUID;

@Accessors(fluent = true)
@AllArgsConstructor
public final class Member {
    private @Nullable MemberId id;
    @Getter
    private NotificationSettings settings;

    public MemberId id() {
        return Objects.requireNonNull(id, "Member.id 초기화가 필요합니다.");
    }

    public void initialize() {
        id = new MemberId(UUID.randomUUID());
    }

    public void replaceNotificationSettings(final NotificationSettings updated) {
        settings = updated;
    }
}
