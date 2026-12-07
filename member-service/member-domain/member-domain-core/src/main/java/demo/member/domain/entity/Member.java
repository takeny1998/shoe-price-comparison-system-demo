package demo.member.domain.entity;

import demo.common.domain.entity.AggregateRoot;

import demo.member.domain.valueobject.NotificationSettings;

import lombok.Getter;
import lombok.experimental.Accessors;

import demo.common.domain.valueobject.MemberId;
import java.util.UUID;
import lombok.Builder;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import demo.member.domain.exception.MemberDomainException;

@Accessors(fluent = true)
public final class Member extends AggregateRoot<@Nullable MemberId> {
    @Getter
    private NotificationSettings settings;

    @Builder
    public Member(final @Nullable MemberId id, final NotificationSettings settings) {
        super(id);
        this.settings = settings;
    }

    public void initialize() {
        setId(new MemberId(UUID.randomUUID()));
    }

    public MemberId memberId() {
        return Optional.ofNullable(id()).orElseThrow(
                () -> new MemberDomainException("등록된 회원의 ID가 필요합니다."));
    }

    public void replaceNotificationSettings(final NotificationSettings updated) {
        settings = updated;
    }
}
