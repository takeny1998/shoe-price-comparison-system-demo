package demo.member.dataaccess.mapper;

import demo.member.dataaccess.entity.MemberEntity;
import demo.member.domain.entity.Member;
import demo.member.domain.valueobject.NotificationSettings;

public final class MemberDataAccessMapper {
    public MemberEntity toEntity(final Member member) {
        return MemberEntity.builder()
                .id(member.memberId())
                .subscribed(member.settings().subscribed())
                .grade(member.settings().grade())
                .minimumProfit(member.settings().minimumProfit())
                .build();
    }

    public Member toDomain(final MemberEntity entity) {
        return Member.builder()
                .id(entity.id())
                .settings(NotificationSettings.builder()
                        .subscribed(entity.subscribed())
                        .grade(entity.grade())
                        .minimumProfit(entity.minimumProfit())
                        .build())
                .build();
    }
}
