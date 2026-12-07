package demo.member.dataaccess.mapper;

import demo.common.domain.valueobject.MemberId;
import demo.member.domain.entity.Member;
import demo.member.domain.valueobject.NotificationSettings;
import lombok.Builder;

public final class MemberDataAccessMapper {
    public MemberSnapshot toSnapshot(final Member member) {
        return MemberSnapshot.builder()
                .id(member.memberId())
                .settings(member.settings())
                .build();
    }

    public Member toDomain(final MemberSnapshot snapshot) {
        return Member.builder()
                .id(snapshot.id())
                .settings(snapshot.settings())
                .build();
    }

    @Builder
    public record MemberSnapshot(MemberId id, NotificationSettings settings) {}
}
