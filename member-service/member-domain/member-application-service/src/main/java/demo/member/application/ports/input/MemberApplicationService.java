package demo.member.application.ports.input;

import demo.common.domain.MemberId;
import demo.member.domain.NotificationSettings;
import java.time.Instant;

public interface MemberApplicationService {
    MemberRegisteredResult register(RegisterMemberCommand command);

    void updateSettings(UpdateMemberSettingsCommand command);

    record RegisterMemberCommand(NotificationSettings settings) {}

    record UpdateMemberSettingsCommand(MemberId memberId, NotificationSettings settings) {}

    record MemberRegisteredResult(MemberId memberId, Instant registeredAt) {}
}
