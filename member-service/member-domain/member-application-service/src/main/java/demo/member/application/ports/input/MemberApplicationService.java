package demo.member.application.ports.input;

import demo.common.domain.MemberId;
import demo.common.domain.MembershipGrade;
import demo.common.domain.Money;
import demo.member.domain.NotificationSettings;
import java.time.Instant;

public interface MemberApplicationService {
    MemberRegisteredResult register(RegisterMemberCommand command);

    void updateSettings(UpdateMemberSettingsCommand command);

    record RegisterMemberCommand(NotificationSettings settings) {
        public RegisterMemberCommand(final boolean subscribed, final int gradeLevel, final Money minimumProfit) {
            this(new NotificationSettings(subscribed, MembershipGrade.fromLevel(gradeLevel), minimumProfit));
        }
    }

    record UpdateMemberSettingsCommand(MemberId memberId, NotificationSettings settings) {}

    record MemberRegisteredResult(MemberId memberId, Instant registeredAt) {}
}
