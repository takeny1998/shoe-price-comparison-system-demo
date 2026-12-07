package demo.member.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import demo.member.domain.valueobject.NotificationSettings;

import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.MemberId;
import java.util.UUID;
import lombok.Builder;

@Accessors(fluent = true)
public final class Member extends AggregateRoot<MemberId> {
    @Getter
    private NotificationSettings settings;

    @Builder
    public Member(final MemberId id, final NotificationSettings settings) {
        super(id);
        this.settings = settings;
    }

    @Builder
    public record Draft(NotificationSettings settings) {
        public Member initialize() {
            return new Member(new MemberId(UUID.randomUUID()), settings);
        }
    }

    public void replaceNotificationSettings(final NotificationSettings updated) {
        settings = updated;
    }
}
