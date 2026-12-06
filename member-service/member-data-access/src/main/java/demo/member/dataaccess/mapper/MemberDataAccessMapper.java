package demo.member.dataaccess.mapper;

import demo.common.domain.valueobject.MemberId;
import demo.member.domain.entity.Member;
import demo.member.domain.valueobject.NotificationSettings;

public final class MemberDataAccessMapper {
    public MemberSnapshot toSnapshot(final Member member) {
        return new MemberSnapshot(member.id(), member.settings());
    }

    public Member toDomain(final MemberSnapshot snapshot) {
        return new Member(snapshot.id(), snapshot.settings());
    }

    public record MemberSnapshot(MemberId id, NotificationSettings settings) {}
}
