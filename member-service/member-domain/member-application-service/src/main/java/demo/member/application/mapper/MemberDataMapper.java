package demo.member.application.mapper;

import demo.common.domain.valueobject.MembershipGrade;
import demo.member.application.ports.input.service.MemberApplicationService.MemberRegisteredResult;
import demo.member.application.ports.input.service.MemberApplicationService.RegisterMemberCommand;
import demo.member.domain.entity.Member;
import demo.member.domain.event.MemberRegisteredEvent;
import demo.member.domain.valueobject.NotificationSettings;

public final class MemberDataMapper {
    public Member toMember(final RegisterMemberCommand command) {
        return Member.builder()
                .settings(new NotificationSettings(command.subscribed(),
                    MembershipGrade.fromLevel(command.gradeLevel()), command.minimumProfit()))
                .build();
    }

    public MemberRegisteredResult toResult(final MemberRegisteredEvent event) {
        return new MemberRegisteredResult(event.member().memberId(), event.createdAt());
    }
}
