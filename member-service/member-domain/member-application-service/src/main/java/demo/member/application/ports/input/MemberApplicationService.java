package demo.member.application.ports.input;

import demo.common.domain.MemberId;
import demo.common.domain.Money;
import demo.member.domain.NotificationSettings;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;

public interface MemberApplicationService {
    MemberRegisteredResult register(RegisterMemberCommand command);

    void updateSettings(UpdateMemberSettingsCommand command);

    record RegisterMemberCommand(boolean subscribed, @Min(0) @Max(2) int gradeLevel, Money minimumProfit) {}

    record UpdateMemberSettingsCommand(MemberId memberId, NotificationSettings settings) {}

    record MemberRegisteredResult(MemberId memberId, Instant registeredAt) {}
}
